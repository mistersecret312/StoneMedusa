package net.mistersecret312.stonemedusa.client.screens;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import net.mistersecret312.stonemedusa.data_attachment.ResearchAttachment;
import net.mistersecret312.stonemedusa.init.AttachmentTypeInit;
import net.mistersecret312.stonemedusa.menus.EngineeringTreeTableMenu;
import net.mistersecret312.stonemedusa.network.ServerboundOpenResearchScreenPacket;
import net.mistersecret312.stonemedusa.research.ResearchEntry;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class EngineeringTreeScreen extends AbstractContainerScreen<EngineeringTreeTableMenu>
{
	private static final int VIEW_X = 8;
	private static final int VIEW_Y = 18;
	private static final int VIEW_W = 240;
	private static final int VIEW_H = 148;

	private static final float VIEWPORT_SCALE = 0.8f;

	private static final int TAB_HEIGHT = 28;
	private static final int TAB_GAP = 3;
	private static final int TAB_ICON_SIZE = 12;
	private static final int TAB_PAD_X = 5;

	private static final int BOX_HEIGHT = 22;
	private static final int ICON_SIZE = 16;
	private static final int CHECK_SPACE = 14;
	private static final int PAD_X = 5;
	private static final int GAP = 5;

	private static final int ROW_SPACING_Y = 44;
	private static final int COL_SPACING_X = 18;

	private static final int VIEW_BG = 0xFFEEDDB8;

	private static final int TAB_BG = 0xFF4B3423;

	private static final int BOX_BG = 0xFFF7EBD2;
	private static final int BOX_BG_COMPLETED = 0xFFDCE6CE;
	private static final int BOX_BORDER = 0xFF8A6844;
	private static final int BOX_BORDER_HOVER = 0xFF5C4024;
	private static final int BOX_BORDER_SELECTED = 0xFFB45309;
	private static final int BOX_BORDER_COMPLETED = 0xFF3F6F3E;

	private static final int INK_TEXT = 0xFF2B1D12;
	private static final int INK_TITLE = 0xFFF3E5C8;
	private static final int INK_TAB = 0xFFEAD7B0;
	private static final int CHECK_GREEN = 0xFF2E7D32;

	private final List<CategoryTab> categoryTabs = new ArrayList<>();
	private final Map<ResourceLocation, NodeLayout> nodes = new LinkedHashMap<>();
	private final List<Edge> edges = new ArrayList<>();

	private ResourceLocation activeCategoryId;

	private double panX = 0;
	private double panY = 0;
	private boolean draggingTree = false;
	private double lastDragX;
	private double lastDragY;

	private int contentMinX;
	private int contentMaxX;
	private int contentMinY;
	private int contentMaxY;

	private ResourceLocation hoveredId;
	private ResourceLocation selectedId;

	public EngineeringTreeScreen(EngineeringTreeTableMenu menu, Inventory playerInventory, Component title)
	{
		super(menu, playerInventory, title);
		this.imageWidth = 256;
		this.imageHeight = 176;
	}

	@Override
	protected void init()
	{
		super.init();
		rebuildCategoriesAndLayout();
	}

	private void rebuildCategoriesAndLayout()
	{
		categoryTabs.clear();
		nodes.clear();
		edges.clear();

		Level level = Minecraft.getInstance().level;
		if (level == null) return;

		Registry<ResearchEntry> registry = level.registryAccess()
												.registry(ResearchEntry.REGISTRY_KEY)
												.orElse(null);
		if (registry == null)
			return;

		Map<ResourceLocation, ResearchEntry> allEntries = new LinkedHashMap<>();
		for (Map.Entry<ResourceKey<ResearchEntry>, ResearchEntry> e : registry.entrySet())
			allEntries.put(e.getKey().location(), e.getValue());

		List<Map.Entry<ResourceLocation, ResearchEntry>> roots = allEntries.entrySet().stream()
			.filter(e -> e.getValue().prerequisites().isEmpty())
			.sorted(Map.Entry.comparingByKey())
			.toList();

		int tabX = this.leftPos + 8;
		int tabY = this.topPos - TAB_HEIGHT + 1;

		for (Map.Entry<ResourceLocation, ResearchEntry> root : roots)
		{
			ResourceLocation id = root.getKey();
			ResearchEntry entry = root.getValue();
			Component tabLabel = Component.translatable("research_category." + id.getNamespace() + "." + entry.name());
			int labelW = this.font.width(tabLabel);
			int tabW = Math.max(TAB_ICON_SIZE + TAB_PAD_X * 2, labelW + TAB_PAD_X * 2);

			categoryTabs.add(new CategoryTab(id, entry, tabLabel, tabX, tabY, tabW, TAB_HEIGHT));
			tabX += tabW + TAB_GAP;
		}

		if (categoryTabs.isEmpty())
			return;

		if (activeCategoryId == null || categoryTabs.stream().noneMatch(t -> t.id.equals(activeCategoryId)))
			activeCategoryId = categoryTabs.getFirst().id;


		Map<ResourceLocation, List<ResourceLocation>> dependents = new HashMap<>();
		for (Map.Entry<ResourceLocation, ResearchEntry> e : allEntries.entrySet())
			for (ResourceLocation prereq : e.getValue().prerequisites())
				dependents.computeIfAbsent(prereq, k -> new ArrayList<>()).add(e.getKey());

		Set<ResourceLocation> visibleIds = new LinkedHashSet<>();
		Queue<ResourceLocation> queue = new ArrayDeque<>();
		visibleIds.add(activeCategoryId);
		queue.add(activeCategoryId);

		while (!queue.isEmpty())
		{
			ResourceLocation current = queue.poll();
			for (ResourceLocation next : dependents.getOrDefault(current, List.of()))
				if (visibleIds.add(next))
					queue.add(next);
		}

		Map<ResourceLocation, ResearchEntry> visibleEntries = new LinkedHashMap<>();
		for (ResourceLocation id : visibleIds)
		{
			ResearchEntry value = allEntries.get(id);
			if (value == null)
				continue;
			visibleEntries.put(id, value);

			Component label = Component.translatable("research_entry." + id.getNamespace() + "." + value.name());
			int textWidth = this.font.width(label);
			int boxWidth = PAD_X + ICON_SIZE + GAP + textWidth + GAP + CHECK_SPACE + PAD_X;
			nodes.put(id, new NodeLayout(id, value, label, boxWidth, BOX_HEIGHT));
		}

		for (Map.Entry<ResourceLocation, ResearchEntry> entry : visibleEntries.entrySet())
		{
			ResourceLocation childId = entry.getKey();
			for (ResourceLocation prereqId : entry.getValue().prerequisites())
				if (nodes.containsKey(prereqId))
					edges.add(new Edge(prereqId, childId));
		}

		Map<ResourceLocation, Integer> depthMap = new HashMap<>();
		Set<ResourceLocation> visiting = new HashSet<>();
		for (ResourceLocation id : nodes.keySet())
			computeDepth(id, visibleEntries, depthMap, visiting);


		Map<Integer, List<NodeLayout>> rows = new TreeMap<>();
		for (NodeLayout node : nodes.values())
		{
			int depth = depthMap.getOrDefault(node.id, 0);
			rows.computeIfAbsent(depth, k -> new ArrayList<>()).add(node);
		}

		Map<ResourceLocation, Integer> centerXById = new HashMap<>();
		for (Map.Entry<Integer, List<NodeLayout>> rowEntry : rows.entrySet())
		{
			int depth = rowEntry.getKey();
			List<NodeLayout> rowNodes = rowEntry.getValue();

			rowNodes.sort((a, b) -> {
				double avgA = averageParentCenter(a.id, visibleEntries, centerXById);
				double avgB = averageParentCenter(b.id, visibleEntries, centerXById);
				int cmp = Double.compare(avgA, avgB);
				return cmp != 0 ? cmp : a.id.compareTo(b.id);
			});

			int totalWidth = 0;
			for (int i = 0; i < rowNodes.size(); i++)
			{
				totalWidth += rowNodes.get(i).width;
				if (i > 0) totalWidth += COL_SPACING_X;
			}

			int cursorX = -totalWidth / 2;
			int y = depth * ROW_SPACING_Y;

			for (NodeLayout node : rowNodes)
			{
				node.x = cursorX;
				node.y = y;
				centerXById.put(node.id, node.x + node.width / 2);
				cursorX += node.width + COL_SPACING_X;
			}
		}

		contentMinX = Integer.MAX_VALUE;
		contentMaxX = Integer.MIN_VALUE;
		contentMinY = Integer.MAX_VALUE;
		contentMaxY = Integer.MIN_VALUE;
		for (NodeLayout node : nodes.values())
		{
			contentMinX = Math.min(contentMinX, node.x);
			contentMaxX = Math.max(contentMaxX, node.x + node.width);
			contentMinY = Math.min(contentMinY, node.y);
			contentMaxY = Math.max(contentMaxY, node.y + node.height);
		}
		if (nodes.isEmpty())
			contentMinX = contentMaxX = contentMinY = contentMaxY = 0;

		panX = 0;
		panY = 0;
		hoveredId = null;
		selectedId = null;
	}

	private int computeDepth(ResourceLocation id, Map<ResourceLocation, ResearchEntry> entries,
			Map<ResourceLocation, Integer> depthMap, Set<ResourceLocation> visiting)
	{
		if (depthMap.containsKey(id))
			return depthMap.get(id);
		if (!visiting.add(id))
			return 0;

		ResearchEntry entry = entries.get(id);
		int maxParentDepth = -1;
		if (entry != null)
			for (ResourceLocation prereq : entry.prerequisites())
				if (entries.containsKey(prereq))
					maxParentDepth = Math.max(maxParentDepth, computeDepth(prereq, entries, depthMap, visiting));

		visiting.remove(id);

		int depth = maxParentDepth + 1;
		depthMap.put(id, depth);
		return depth;
	}

	private double averageParentCenter(ResourceLocation id, Map<ResourceLocation, ResearchEntry> entries,
			Map<ResourceLocation, Integer> centerXById)
	{
		ResearchEntry entry = entries.get(id);
		if (entry == null || entry.prerequisites().isEmpty())
			return 0.0;

		double sum = 0.0;
		int count = 0;
		for (ResourceLocation prereq : entry.prerequisites())
		{
			Integer cx = centerXById.get(prereq);
			if (cx != null)
			{
				sum += cx;
				count++;
			}
		}
		return count == 0 ? 0.0 : sum / count;
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
	{
		int x = this.leftPos;
		int y = this.topPos;

		for (CategoryTab tab : categoryTabs)
		{
			int h = tab.height;
			int ty = tab.y;

			graphics.fill(tab.x, ty, tab.x + tab.width, ty + h, TAB_BG);

			int iconX = tab.x + (tab.width - TAB_ICON_SIZE) / 2;
			int iconY = ty + 3;
			PoseStack poseStack = graphics.pose();
			poseStack.pushPose();
			poseStack.translate(iconX, iconY, 0);
			float iconScale = TAB_ICON_SIZE / 256.0f;
			poseStack.scale(iconScale, iconScale, 1.0f);
			graphics.blit(tab.entry.icon(), 0, 0, 0, 0, 256, 256, 256, 256);
			poseStack.popPose();

			int textW = this.font.width(tab.label);
			float textScale = textW > tab.width - 4 ? (float) (tab.width - 4) / textW : 1.0f;
			poseStack.pushPose();
			poseStack.translate(tab.x + tab.width / 2.0f, ty + TAB_ICON_SIZE + 5, 0);
			poseStack.scale(textScale, textScale, 1.0f);

			FormattedCharSequence formattedcharsequence = tab.label.getVisualOrderText();
			graphics.drawString(font, formattedcharsequence, -font.width(formattedcharsequence) / 2, 0, INK_TAB, false);

			poseStack.popPose();
		}

		int vx0 = x + VIEW_X;
		int vy0 = y + VIEW_Y;
		int vx1 = vx0 + VIEW_W;
		int vy1 = vy0 + VIEW_H;

		graphics.fill(vx0, vy0, vx1, vy1, VIEW_BG);

		graphics.enableScissor(vx0, vy0, vx1, vy1);

		PoseStack poseStack = graphics.pose();
		poseStack.pushPose();
		poseStack.translate(vx0, vy0, 0);
		poseStack.scale(VIEWPORT_SCALE, VIEWPORT_SCALE, 1.0f);

		int virtualW = (int) (VIEW_W / VIEWPORT_SCALE);
		int originX = virtualW / 2 + (int) Math.round(panX);
		int originY = 18 + (int) Math.round(panY);

		PrerequisitesLineHelper.ArrowStyle arrowStyle = PrerequisitesLineHelper.ArrowStyle.parchmentStyle();

		for (Edge edge : edges)
		{
			NodeLayout fromNode = nodes.get(edge.from);
			NodeLayout toNode = nodes.get(edge.to);
			if (fromNode == null || toNode == null)
				continue;

			PrerequisitesLineHelper.Point fromPt = new PrerequisitesLineHelper.Point(
					originX + fromNode.x + fromNode.width / 2,
					originY + fromNode.y + fromNode.height);

			PrerequisitesLineHelper.Point toPt = new PrerequisitesLineHelper.Point(
					originX + toNode.x + toNode.width / 2,
					originY + toNode.y);

			PrerequisitesLineHelper.drawArrowFromAbove(graphics, fromPt, toPt, arrowStyle);
		}

		for (NodeLayout node : nodes.values())
		{
			int bx = originX + node.x;
			int by = originY + node.y;
			boolean completed = Minecraft.getInstance().player.getData(AttachmentTypeInit.RESEARCH).isCompleted(node.id);
			boolean hovered = node.id.equals(hoveredId);
			boolean selected = node.id.equals(selectedId);

			int bgColor = completed ? BOX_BG_COMPLETED : BOX_BG;
			int borderColor = selected ? BOX_BORDER_SELECTED
									  : hovered ? BOX_BORDER_HOVER
												: completed ? BOX_BORDER_COMPLETED
														  : BOX_BORDER;

			graphics.fill(bx, by, bx + node.width, by + node.height, bgColor);
			graphics.renderOutline(bx, by, node.width, node.height, borderColor);

			int iconX = bx + PAD_X;
			int iconY = by + (node.height - ICON_SIZE) / 2;
			poseStack.pushPose();
			poseStack.translate(iconX, iconY, 0);
			float scale = ICON_SIZE / 256.0f;
			poseStack.scale(scale, scale, 1.0f);
			graphics.blit(node.entry.icon(), 0, 0, 0, 0, 256, 256, 256, 256);
			poseStack.popPose();

			int textX = iconX + ICON_SIZE + GAP;
			int textY = by + (node.height - this.font.lineHeight) / 2 + 1;
			graphics.drawString(this.font, node.label, textX, textY, INK_TEXT, false);

			if (completed)
			{
				int checkX = bx + node.width - PAD_X - 10;
				int checkY = by + (node.height - this.font.lineHeight) / 2 + 1;
				graphics.drawString(this.font, Component.literal("✔"), checkX, checkY, CHECK_GREEN, false);
			}
		}

		poseStack.popPose();
		graphics.disableScissor();
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		updateHoveredNode(mouseX, mouseY);
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
		super.render(graphics, mouseX, mouseY, partialTick);
		this.renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
		graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, INK_TITLE, false);
	}

	private void updateHoveredNode(int mouseX, int mouseY)
	{
		hoveredId = null;
		if (!isInsideViewport(mouseX, mouseY))
			return;

		int vx0 = this.leftPos + VIEW_X;
		int vy0 = this.topPos + VIEW_Y;
		int virtualMouseX = (int) ((mouseX - vx0) / VIEWPORT_SCALE);
		int virtualMouseY = (int) ((mouseY - vy0) / VIEWPORT_SCALE);

		int virtualW = (int) (VIEW_W / VIEWPORT_SCALE);
		int originX = virtualW / 2 + (int) Math.round(panX);
		int originY = 18 + (int) Math.round(panY);

		for (NodeLayout node : nodes.values())
		{
			int bx = originX + node.x;
			int by = originY + node.y;
			if (virtualMouseX >= bx && virtualMouseX <= bx + node.width
						&& virtualMouseY >= by && virtualMouseY <= by + node.height)
			{
				hoveredId = node.id;
				break;
			}
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		if (button == 0)
		{
			for (CategoryTab tab : categoryTabs)
			{
				if (mouseX >= tab.x && mouseX <= tab.x + tab.width
							&& mouseY >= tab.y && mouseY <= tab.y + tab.height)
				{
					if (!tab.id.equals(activeCategoryId))
					{
						activeCategoryId = tab.id;
						rebuildCategoriesAndLayout();
					}
					return true;
				}
			}

			if (isInsideViewport(mouseX, mouseY))
			{
				updateHoveredNode((int) mouseX, (int) mouseY);
				if (hoveredId != null)
				{
					onResearchClicked(hoveredId, nodes.get(hoveredId).entry);
					selectedId = hoveredId;
					return true;
				}

				draggingTree = true;
				lastDragX = mouseX;
				lastDragY = mouseY;
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY)
	{
		if (draggingTree && button == 0)
		{
			panX += (mouseX - lastDragX) / VIEWPORT_SCALE;
			panY += (mouseY - lastDragY) / VIEWPORT_SCALE;
			lastDragX = mouseX;
			lastDragY = mouseY;
			clampPan();
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button)
	{
		if (button == 0 && draggingTree)
		{
			draggingTree = false;
			return true;
		}
		return super.mouseReleased(mouseX, mouseY, button);
	}

	private void clampPan()
	{
		int contentW = contentMaxX - contentMinX;
		int contentH = contentMaxY - contentMinY;
		double maxPanX = Math.max(40, contentW / 2.0 + 40);
		double maxPanY = Math.max(40, contentH + 20);
		panX = Mth.clamp(panX, -maxPanX, maxPanX);
		panY = Mth.clamp(panY, -maxPanY, 40);
	}

	private boolean isInsideViewport(double mouseX, double mouseY)
	{
		int vx0 = this.leftPos + VIEW_X;
		int vy0 = this.topPos + VIEW_Y;
		return mouseX >= vx0 && mouseX <= vx0 + VIEW_W && mouseY >= vy0 && mouseY <= vy0 + VIEW_H;
	}

	protected void onResearchClicked(ResourceLocation researchId, ResearchEntry entry)
	{
		if (this.minecraft != null && this.minecraft.player != null && this.selectedId != null)
		{
			if(this.selectedId.equals(researchId))
			{
				ResearchAttachment research = minecraft.player.getData(AttachmentTypeInit.RESEARCH.get());
				for(ResourceLocation prereqId : entry.prerequisites())
				{
					if(!research.isCompleted(prereqId))
						return;
				}

				research.latestResearch = researchId;
				PacketDistributor.sendToServer(new ServerboundOpenResearchScreenPacket(researchId, menu.blockEntity.getBlockPos()));
			}
		}
	}

	private record Edge(ResourceLocation from, ResourceLocation to) {}

	private record CategoryTab(ResourceLocation id, ResearchEntry entry, Component label,
			int x, int y, int width, int height) {}

	private static final class NodeLayout
	{
		final ResourceLocation id;
		final ResearchEntry entry;
		final Component label;
		final int width;
		final int height;
		int x;
		int y;

		NodeLayout(ResourceLocation id, ResearchEntry entry, Component label, int width, int height) {
			this.id = id;
			this.entry = entry;
			this.label = label;
			this.width = width;
			this.height = height;
		}
	}
}
