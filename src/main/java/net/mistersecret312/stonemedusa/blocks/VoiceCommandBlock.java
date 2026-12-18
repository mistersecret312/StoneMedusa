package net.mistersecret312.stonemedusa.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.WeightedPressurePlateBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.mistersecret312.stonemedusa.block_entities.EngineeringTableBlockEntity;
import net.mistersecret312.stonemedusa.block_entities.VoiceCommandBlockEntity;
import net.mistersecret312.stonemedusa.items.MedusaItem;
import net.mistersecret312.stonemedusa.medusa.IMedusa;
import net.mistersecret312.stonemedusa.medusa.MedusaBeam;
import net.mistersecret312.stonemedusa.medusa.MedusaSettings;
import net.mistersecret312.stonemedusa.medusa.source.MedusaSource;
import net.mistersecret312.stonemedusa.menus.EngineeringStorageMenu;
import net.mistersecret312.stonemedusa.menus.VoiceCommandMenu;
import net.mistersecret312.stonemedusa.util.MedusaUtil;
import org.jetbrains.annotations.Nullable;

import java.text.NumberFormat;
import java.util.List;
import java.util.UUID;

public class VoiceCommandBlock extends BaseEntityBlock
{
	public static final MapCodec<VoiceCommandBlock> CODEC = simpleCodec(VoiceCommandBlock::new);

	public VoiceCommandBlock(Properties properties)
	{
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
											   BlockHitResult hitResult)
	{
		if(!level.isClientSide() && level.getBlockEntity(pos) instanceof VoiceCommandBlockEntity blockEntity)
		{
			if(hitResult.getDirection().equals(Direction.UP))
				player.openMenu(new SimpleMenuProvider(blockEntity, Component.literal("")), pos);
			return InteractionResult.SUCCESS;
		}

		return InteractionResult.PASS;
	}

	@Override
	public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction)
	{
		return true;
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
								   BlockPos neighborPos, boolean movedByPiston)
	{
		boolean hasSignal = level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above());
		if(hasSignal)
			level.scheduleTick(pos, state.getBlock(), 2);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
	{
		boolean hasSignal = level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above());
		if(!hasSignal)
			return;

		BlockEntity blockEntity = level.getBlockEntity(pos);
		if(blockEntity instanceof VoiceCommandBlockEntity commandBlockEntity)
		{
			float meters = commandBlockEntity.meters;
			float seconds = commandBlockEntity.seconds;

			NumberFormat format = NumberFormat.getNumberInstance();
			format.setGroupingUsed(false);
			String meter = format.format(meters);
			String second = format.format(seconds);

			if(meters == 0 || seconds == 0)
				return;

			AABB box = new AABB(pos).inflate(6);
			List<Player> players = level.getEntitiesOfClass(Player.class, box);
			for(Player player : players)
			{
				ClipContext context = new ClipContext(pos.getCenter(), player.position(), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)
				{
					@Override
					public VoxelShape getBlockShape(BlockState blockState, BlockGetter level, BlockPos pos)
					{
						if(!blockState.is(TagKey.create(Registries.BLOCK,
								ResourceLocation.withDefaultNamespace("dampens_vibrations"))))
							return Shapes.empty();

						return super.getBlockShape(blockState, level, pos);
					}
				};

				BlockHitResult result = level.clip(context);
				if(result.getType().equals(HitResult.Type.BLOCK))
				{
					BlockPos hitPos = result.getBlockPos();
					BlockState hitState = level.getBlockState(hitPos);
					boolean isDamper = hitState.is(TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("dampens_vibrations")));
					if(isDamper)
						continue;
				}

				String meterStr = "meter";
				String secondStr = "second";
				if(meters != 1)
					meterStr += "s";
				if(seconds != 1)
					secondStr += "s";

				player.displayClientMessage(Component.literal(
						"<???> " + meter + " " + meterStr + " " + second + " " + secondStr),
						false);
			}

			List<MedusaSource> sourceList = MedusaUtil.scanForMedusas(level, box);
			for(MedusaSource source : sourceList)
			{
				ItemStack stack = source.getMedusaItem(level);
				IMedusa medusa = source.resolve(level);
				if(medusa != null && stack != null && stack.getItem() instanceof MedusaItem medusaItem)
				{
					if(MedusaItem.isActive(stack))
						continue;

					UUID id = MedusaItem.getDeviceId(stack);
					MedusaSettings.MedusaPosition position = source.providePosition(level);
					if(position == null)
						position = new MedusaSettings.MedusaPosition(pos.getCenter().toVector3f(),
								level.dimension());

					ClipContext context = new ClipContext(pos.getCenter(), new Vec3(position.position()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())
					{
						@Override
						public VoxelShape getBlockShape(BlockState blockState, BlockGetter level, BlockPos pos)
						{
							if(!blockState.is(TagKey.create(Registries.BLOCK,
									ResourceLocation.withDefaultNamespace("dampens_vibrations"))))
								return Shapes.empty();

							return super.getBlockShape(blockState, level, pos);
						}
					};

					BlockHitResult result = level.clip(context);
					if(result.getType().equals(HitResult.Type.BLOCK))
					{
						BlockPos hitPos = result.getBlockPos();
						BlockState hitState = level.getBlockState(hitPos);
						boolean isDamper = hitState.is(TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("dampens_vibrations")));
						if(isDamper)
							continue;
					}

					double speed = 0.01 + (0.15d * Mth.sqrt(meters));
					MedusaSettings settings = new MedusaSettings(meters, speed, 0x00FF00,
							position, id, source);
					MedusaBeam beam = new MedusaBeam(settings, medusaItem.getDeviceID(level));
					int ticks = (int) (seconds*20);
					beam.setMaxDelay(ticks);
					beam.setDelayTicker(ticks);
					medusa.emitBeam(level, beam);
				}
			}
		}
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec()
	{
		return CODEC;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new VoiceCommandBlockEntity(pos, state);
	}
}
