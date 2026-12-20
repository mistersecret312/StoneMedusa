package net.mistersecret312.stonemedusa.client.screens;

import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

public final class PrerequisitesLineHelper
{
    private PrerequisitesLineHelper()
    {

    }

    public record Point(int x, int y)
    {

    }

    public record ArrowStyle(int lineColor, int headColor, int thickness,
            int headWidth, int headHeight, int clearanceAboveTarget)
    {
        public static ArrowStyle defaultStyle()
        {
            return new ArrowStyle(0xFFD0D7DE, 0xFFFFFFFF, 2,
                    7, 5, 12);
        }

        public static ArrowStyle parchmentStyle()
        {
            return new ArrowStyle(0xFF5A3E28, 0xFF3B2616, 2,
                    7, 5, 12);
        }
    }

    public static List<Point> planArrowFromAbove(Point from, Point to, int clearanceAboveTarget)
    {
        List<Point> points = new ArrayList<>();
        points.add(from);

        int clearanceY = to.y() - Math.max(4, clearanceAboveTarget);

        if (from.x() == to.x() && from.y() < to.y())
        {
            points.add(to);
            return simplifyCollinear(points);
        }

        if (from.y() < clearanceY)
        {
            points.add(new Point(from.x(), clearanceY));
            points.add(new Point(to.x(), clearanceY));
            points.add(to);
            return simplifyCollinear(points);
        }

        int hopY = Math.min(from.y() - Math.max(4, clearanceAboveTarget), clearanceY);
        if (from.x() != to.x())
        {
            points.add(new Point(from.x(), hopY));
            points.add(new Point(to.x(), hopY));
        }
        else
        {
            int sideX = to.x() + 16;
            points.add(new Point(from.x(), from.y() - 4));
            points.add(new Point(sideX, from.y() - 4));
            points.add(new Point(sideX, clearanceY));
            points.add(new Point(to.x(), clearanceY));
        }
        points.add(to);

        return simplifyCollinear(points);
    }

    public static void drawArrowFromAbove(GuiGraphics graphics, Point from, Point to, ArrowStyle style)
    {
        List<Point> path = planArrowFromAbove(from, to, style.clearanceAboveTarget());
        drawPolyline(graphics, path, style.lineColor(), style.thickness());
//        drawDownArrowhead(graphics, to, style.headColor(), style.headWidth(), style.headHeight());
    }

    public static void drawPolyline(GuiGraphics graphics, List<Point> points, int color, int thickness)
    {
        if (points.size() < 2)
            return;

        int half = thickness / 2;
        for (int i = 0; i < points.size() - 1; i++)
        {
            Point a = points.get(i);
            Point b = points.get(i + 1);

            if (a.x() == b.x())
            {
                int minY = Math.min(a.y(), b.y());
                int maxY = Math.max(a.y(), b.y());
                graphics.fill(a.x() - half, minY, a.x() - half + thickness, maxY, color);
            }
            else if (a.y() == b.y())
            {
                int minX = Math.min(a.x(), b.x());
                int maxX = Math.max(a.x(), b.x());
                graphics.fill(minX, a.y() - half, maxX, a.y() - half + thickness, color);
            }
            else
            {
                Point mid = new Point(b.x(), a.y());
                drawPolyline(graphics, List.of(a, mid, b), color, thickness);
            }
        }
    }

    public static void drawDownArrowhead(GuiGraphics graphics, Point tip, int color, int width, int height)
    {
        int halfWidth = width / 2;
        for (int row = 0; row < height; row++) {
            int y = tip.y() - height + row;
            int span = Math.max(0, (row * halfWidth) / Math.max(1, height - 1));
            graphics.fill(tip.x() - span, y, tip.x() + span + 1, y + 1, color);
        }
    }


    public static List<Point> simplifyCollinear(List<Point> points)
    {
        if (points.size() <= 2)
            return points;

        List<Point> out = new ArrayList<>();
        out.add(points.getFirst());

        for (int i = 1; i < points.size() - 1; i++)
        {
            Point prev = out.get(i-1);
            Point curr = points.get(i);
            Point next = points.get(i + 1);

            boolean sameX = prev.x() == curr.x() && curr.x() == next.x();
            boolean sameY = prev.y() == curr.y() && curr.y() == next.y();
            boolean duplicate = curr.equals(prev);

            if (!sameX && !sameY && !duplicate)
                out.add(curr);
        }

        Point last = points.getLast();
        if (!out.getLast().equals(last))
            out.add(last);

        return out;
    }
}