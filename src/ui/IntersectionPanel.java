package ui;

import engine.Intersection;
import model.Direction;
import model.EmergencyVehicle;
import model.Lane;
import model.LightState;
import model.RegularVehicle;
import model.TrafficLight;
import model.Vehicle;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;

public class IntersectionPanel extends JPanel {
    private Intersection intersection;
    private Map<Direction, Deque<Vehicle>> visualQueues;

    private static final Color BG_GRASS = new Color(224, 236, 225);
    private static final Color ROAD_ASPHALT = new Color(52, 58, 66);
    private static final Color ROAD_BORDER = new Color(36, 40, 46);
    private static final Color LANE_DIVIDER = new Color(245, 208, 76);
    private static final Color STOP_LINE = new Color(240, 244, 248);

    private static final Color LAMP_RED_ON = new Color(239, 68, 68);
    private static final Color LAMP_RED_OFF = new Color(85, 32, 32);
    private static final Color LAMP_YELLOW_ON = new Color(250, 204, 21);
    private static final Color LAMP_YELLOW_OFF = new Color(92, 76, 24);
    private static final Color LAMP_GREEN_ON = new Color(34, 197, 94);
    private static final Color LAMP_GREEN_OFF = new Color(26, 78, 44);

    private static final Color COLOR_MOTOR = new Color(20, 184, 166);
    private static final Color COLOR_CAR = new Color(59, 130, 246);
    private static final Color COLOR_TRUCK = new Color(245, 158, 11);
    private static final Color COLOR_EMERGENCY = new Color(220, 38, 38);

    public IntersectionPanel(Intersection intersection, Map<Direction, Deque<Vehicle>> visualQueues) {
        this.intersection = intersection;
        this.visualQueues = visualQueues;
        setPreferredSize(new Dimension(620, 620));
        setBackground(BG_GRASS);
    }

    public void updateData(Intersection intersection, Map<Direction, Deque<Vehicle>> visualQueues) {
        this.intersection = intersection;
        this.visualQueues = visualQueues;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (intersection == null) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int cx = w / 2;
        int cy = h / 2;
        int roadWidth = Math.min(w, h) / 4;
        roadWidth = Math.max(120, Math.min(roadWidth, 160));
        int halfRoad = roadWidth / 2;

        drawRoads(g2, w, h, cx, cy, roadWidth, halfRoad);
        drawDirectionLabels(g2, w, h, cx, cy, halfRoad);
        drawAllTrafficLights(g2, cx, cy, halfRoad);
        drawAllVehicleQueues(g2, w, h, cx, cy, halfRoad);
        drawEmergencyBanner(g2, w);
        drawLegend(g2, w, h);

        g2.dispose();
    }

    private void drawRoads(Graphics2D g2, int w, int h, int cx, int cy, int roadWidth, int halfRoad) {
        // Badan jalan vertikal & horizontal
        g2.setColor(ROAD_ASPHALT);
        g2.fillRect(cx - halfRoad, 0, roadWidth, h);
        g2.fillRect(0, cy - halfRoad, w, roadWidth);

        // Garis tepi jalan
        g2.setColor(ROAD_BORDER);
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(cx - halfRoad, 0, cx - halfRoad, cy - halfRoad);
        g2.drawLine(cx + halfRoad, 0, cx + halfRoad, cy - halfRoad);
        g2.drawLine(cx - halfRoad, cy + halfRoad, cx - halfRoad, h);
        g2.drawLine(cx + halfRoad, cy + halfRoad, cx + halfRoad, h);

        g2.drawLine(0, cy - halfRoad, cx - halfRoad, cy - halfRoad);
        g2.drawLine(0, cy + halfRoad, cx - halfRoad, cy + halfRoad);
        g2.drawLine(cx + halfRoad, cy - halfRoad, w, cy - halfRoad);
        g2.drawLine(cx + halfRoad, cy + halfRoad, w, cy + halfRoad);

        // Garis tengah putus-putus
        g2.setColor(LANE_DIVIDER);
        float[] dash = {10f, 10f};
        g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
        g2.drawLine(cx, 0, cx, cy - halfRoad - 12);
        g2.drawLine(cx, cy + halfRoad + 12, cx, h);
        g2.drawLine(0, cy, cx - halfRoad - 12, cy);
        g2.drawLine(cx + halfRoad + 12, cy, w, cy);

        // Garis berhenti (stop line) pada tiap jalur masuk
        g2.setColor(STOP_LINE);
        g2.setStroke(new BasicStroke(4f));
        // NORTH (datang dari atas, di sisi kiri jalur vertikal)
        g2.drawLine(cx - halfRoad + 6, cy - halfRoad - 8, cx - 4, cy - halfRoad - 8);
        // SOUTH (datang dari bawah, di sisi kanan jalur vertikal)
        g2.drawLine(cx + 4, cy + halfRoad + 8, cx + halfRoad - 6, cy + halfRoad + 8);
        // WEST (datang dari kiri, di sisi bawah jalur horizontal)
        g2.drawLine(cx - halfRoad - 8, cy + 4, cx - halfRoad - 8, cy + halfRoad - 6);
        // EAST (datang dari kanan, di sisi atas jalur horizontal)
        g2.drawLine(cx + halfRoad + 8, cy - halfRoad + 6, cx + halfRoad + 8, cy - 4);

        // Kotak tengah persimpangan
        g2.setColor(new Color(255, 255, 255, 35));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRect(cx - halfRoad + 8, cy - halfRoad + 8, roadWidth - 16, roadWidth - 16);
    }

    private void drawDirectionLabels(Graphics2D g2, int w, int h, int cx, int cy, int halfRoad) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));

        drawLaneInfoBadge(g2, Direction.NORTH, cx - halfRoad - 115, 52);
        drawLaneInfoBadge(g2, Direction.SOUTH, cx + halfRoad + 12, h - 86);
        drawLaneInfoBadge(g2, Direction.WEST, 14, cy + halfRoad + 14);
        drawLaneInfoBadge(g2, Direction.EAST, w - 122, cy - halfRoad - 54);
    }

    private void drawLaneInfoBadge(Graphics2D g2, Direction direction, int x, int y) {
        Lane lane = intersection.getLaneByDirection(direction);
        int badgeW = 108;
        int badgeH = 40;

        g2.setColor(new Color(255, 255, 255, 230));
        g2.fillRoundRect(x, y, badgeW, badgeH, 10, 10);
        g2.setColor(lane.hasEmergencyVehicle() ? COLOR_EMERGENCY : new Color(148, 163, 184));
        g2.setStroke(new BasicStroke(lane.hasEmergencyVehicle() ? 2f : 1.2f));
        g2.drawRoundRect(x, y, badgeW, badgeH, 10, 10);

        g2.setColor(new Color(30, 41, 59));
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.drawString(direction.name(), x + 8, y + 16);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.setColor(new Color(71, 85, 105));
        String info = String.format("Q:%d/%d | %.1f", lane.getQueueLength(), lane.getMaxCapacity(), lane.calculateDensityWeight());
        g2.drawString(info, x + 8, y + 32);
    }

    private void drawAllTrafficLights(Graphics2D g2, int cx, int cy, int halfRoad) {
        // NORTH: kiri atas persimpangan
        drawTrafficLightBox(g2, intersection.getLaneByDirection(Direction.NORTH).getTrafficLight(),
                cx - halfRoad - 44, cy - halfRoad - 92);
        // SOUTH: kanan bawah persimpangan
        drawTrafficLightBox(g2, intersection.getLaneByDirection(Direction.SOUTH).getTrafficLight(),
                cx + halfRoad + 12, cy + halfRoad + 12);
        // WEST: kiri bawah persimpangan
        drawTrafficLightBox(g2, intersection.getLaneByDirection(Direction.WEST).getTrafficLight(),
                cx - halfRoad - 44, cy + halfRoad + 12);
        // EAST: kanan atas persimpangan
        drawTrafficLightBox(g2, intersection.getLaneByDirection(Direction.EAST).getTrafficLight(),
                cx + halfRoad + 12, cy - halfRoad - 92);
    }

    private void drawTrafficLightBox(Graphics2D g2, TrafficLight light, int x, int y) {
        int boxW = 32;
        int boxH = 82;

        g2.setColor(new Color(24, 28, 34));
        g2.fillRoundRect(x, y, boxW, boxH, 8, 8);
        g2.setColor(new Color(100, 116, 139));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(x, y, boxW, boxH, 8, 8);

        LightState state = light.getState();
        int r = 14;
        int lx = x + (boxW - r) / 2;

        g2.setColor(state == LightState.RED ? LAMP_RED_ON : LAMP_RED_OFF);
        g2.fillOval(lx, y + 7, r, r);

        g2.setColor(state == LightState.YELLOW ? LAMP_YELLOW_ON : LAMP_YELLOW_OFF);
        g2.fillOval(lx, y + 25, r, r);

        g2.setColor(state == LightState.GREEN ? LAMP_GREEN_ON : LAMP_GREEN_OFF);
        g2.fillOval(lx, y + 43, r, r);

        // Hitung mundur sisa waktu
        g2.setFont(new Font("Monospaced", Font.BOLD, 11));
        g2.setColor(Color.WHITE);
        String timerText = light.getRemainingTime() + "s";
        FontMetrics fm = g2.getFontMetrics();
        int tx = x + (boxW - fm.stringWidth(timerText)) / 2;
        g2.drawString(timerText, tx, y + 74);
    }

    private void drawAllVehicleQueues(Graphics2D g2, int w, int h, int cx, int cy, int halfRoad) {
        int laneCenterOffset = halfRoad / 2;
        int maxVisible = 6;

        // NORTH: antrean membentang ke atas dari garis stop (cx - laneCenterOffset, cy - halfRoad - 18)
        drawQueueVertical(g2, Direction.NORTH, cx - laneCenterOffset, cy - halfRoad - 18, -1, maxVisible);

        // SOUTH: antrean membentang ke bawah dari garis stop (cx + laneCenterOffset, cy + halfRoad + 18)
        drawQueueVertical(g2, Direction.SOUTH, cx + laneCenterOffset, cy + halfRoad + 18, 1, maxVisible);

        // WEST: antrean membentang ke kiri dari garis stop (cx - halfRoad - 18, cy + laneCenterOffset)
        drawQueueHorizontal(g2, Direction.WEST, cx - halfRoad - 18, cy + laneCenterOffset, -1, maxVisible);

        // EAST: antrean membentang ke kanan dari garis stop (cx + halfRoad + 18, cy - laneCenterOffset)
        drawQueueHorizontal(g2, Direction.EAST, cx + halfRoad + 18, cy - laneCenterOffset, 1, maxVisible);
    }

    private List<Vehicle> getQueueList(Direction direction) {
        if (visualQueues == null || !visualQueues.containsKey(direction)) {
            return Collections.emptyList();
        }
        return new ArrayList<>(visualQueues.get(direction));
    }

    private void drawQueueVertical(Graphics2D g2, Direction direction, int centerX, int startY, int dirSign, int maxVisible) {
        List<Vehicle> list = getQueueList(direction);
        int cursorY = startY;

        int count = Math.min(list.size(), maxVisible);
        for (int i = 0; i < count; i++) {
            Vehicle v = list.get(i);
            int vw = getVehicleBreadth(v);
            int vh = getVehicleLength(v);
            int drawY = (dirSign < 0) ? (cursorY - vh) : cursorY;
            drawVehicleBox(g2, direction, v, centerX - vw / 2, drawY, vw, vh);
            cursorY += dirSign * (vh + 7);
        }

        if (list.size() > maxVisible) {
            int extra = list.size() - maxVisible;
            int drawY = (dirSign < 0) ? (cursorY - 16) : cursorY + 12;
            drawOverflowBadge(g2, "+" + extra, centerX - 14, drawY);
        }
    }

    private void drawQueueHorizontal(Graphics2D g2, Direction direction, int startX, int centerY, int dirSign, int maxVisible) {
        List<Vehicle> list = getQueueList(direction);
        int cursorX = startX;

        int count = Math.min(list.size(), maxVisible);
        for (int i = 0; i < count; i++) {
            Vehicle v = list.get(i);
            int vw = getVehicleLength(v);
            int vh = getVehicleBreadth(v);
            int drawX = (dirSign < 0) ? (cursorX - vw) : cursorX;
            drawVehicleBox(g2, direction, v, drawX, centerY - vh / 2, vw, vh);
            cursorX += dirSign * (vw + 7);
        }

        if (list.size() > maxVisible) {
            int extra = list.size() - maxVisible;
            int drawX = (dirSign < 0) ? (cursorX - 28) : cursorX + 4;
            drawOverflowBadge(g2, "+" + extra, drawX, centerY - 8);
        }
    }

    private int getVehicleLength(Vehicle v) {
        if (v instanceof RegularVehicle) {
            String cat = ((RegularVehicle) v).getCategory();
            if ("MOTORCYCLE".equals(cat)) {
                return 24;
            }
            if ("TRUCK".equals(cat)) {
                return 42;
            }
        }
        return 32;
    }

    private int getVehicleBreadth(Vehicle v) {
        if (v instanceof RegularVehicle && "MOTORCYCLE".equals(((RegularVehicle) v).getCategory())) {
            return 20;
        }
        return 26;
    }

    /**
     * Menggambar kendaraan sebagai ikon vektor (tampak atas) menggunakan Graphics2D.
     * Kendaraan digambar pada sistem koordinat lokal (depan = sumbu +X) lalu diputar
     * sesuai arah laju jalur agar selalu menghadap ke persimpangan.
     */
    private void drawVehicleBox(Graphics2D g2, Direction direction, Vehicle v, int x, int y, int width, int height) {
        // Bayangan lembut di bawah kendaraan
        boolean isMotorcycle = v instanceof RegularVehicle
                && "MOTORCYCLE".equals(((RegularVehicle) v).getCategory());
        g2.setColor(new Color(0, 0, 0, 55));
        if (isMotorcycle) {
            g2.fillOval(x + 4, y + 5, width - 6, height - 8);
        } else {
            g2.fillRoundRect(x + 2, y + 3, width, height, 8, 8);
        }

        AffineTransform original = g2.getTransform();
        g2.translate(x + width / 2.0, y + height / 2.0);
        g2.rotate(headingAngle(direction));

        double len = Math.max(width, height);
        double br = Math.min(width, height);

        if (v instanceof EmergencyVehicle) {
            EmergencyVehicle ev = (EmergencyVehicle) v;
            String type = ev.getEmergencyType();
            if (type.startsWith("FIRE")) {
                drawFireTruck(g2, len, br, ev.isEmergency());
            } else if (type.startsWith("POLICE")) {
                drawPoliceCar(g2, len, br, ev.isEmergency());
            } else {
                drawAmbulance(g2, len, br, ev.isEmergency());
            }
        } else if (v instanceof RegularVehicle) {
            String cat = ((RegularVehicle) v).getCategory();
            if ("MOTORCYCLE".equals(cat)) {
                drawMotorcycle(g2, len, br);
            } else if ("TRUCK".equals(cat)) {
                drawTruck(g2, len, br);
            } else {
                drawCar(g2, len, br, COLOR_CAR);
            }
        } else {
            drawCar(g2, len, br, COLOR_CAR);
        }

        g2.setTransform(original);
    }

    private double headingAngle(Direction direction) {
        switch (direction) {
            case NORTH:
                return Math.PI / 2;      // datang dari atas, menghadap ke bawah
            case SOUTH:
                return -Math.PI / 2;     // datang dari bawah, menghadap ke atas
            case EAST:
                return Math.PI;          // datang dari kanan, menghadap ke kiri
            case WEST:
            default:
                return 0;                // datang dari kiri, menghadap ke kanan
        }
    }

    private Color lighten(Color c, double f) {
        return new Color(
                Math.min(255, (int) (c.getRed() + (255 - c.getRed()) * f)),
                Math.min(255, (int) (c.getGreen() + (255 - c.getGreen()) * f)),
                Math.min(255, (int) (c.getBlue() + (255 - c.getBlue()) * f)));
    }

    private Color darken(Color c, double f) {
        return new Color((int) (c.getRed() * f), (int) (c.getGreen() * f), (int) (c.getBlue() * f));
    }

    private void fillBody(Graphics2D g2, double x, double w, double bh, Color base, Color outline,
                          float outlineWidth, double arc) {
        RoundRectangle2D body = new RoundRectangle2D.Double(x, -bh, w, 2 * bh, arc, arc);
        g2.setPaint(new GradientPaint(0f, (float) -bh, lighten(base, 0.28), 0f, (float) bh, base));
        g2.fill(body);
        g2.setColor(outline);
        g2.setStroke(new BasicStroke(outlineWidth));
        g2.draw(body);
    }

    private void drawWheelPair(Graphics2D g2, double cx, double bh, double wheelLength) {
        g2.setColor(new Color(17, 24, 39));
        g2.fill(new RoundRectangle2D.Double(cx - wheelLength / 2, -bh - 2, wheelLength, 4, 2, 2));
        g2.fill(new RoundRectangle2D.Double(cx - wheelLength / 2, bh - 2, wheelLength, 4, 2, 2));
    }

    private void fillGlass(Graphics2D g2, double x, double y, double w, double h) {
        g2.setColor(new Color(186, 224, 250));
        g2.fill(new RoundRectangle2D.Double(x, y, w, h, 3, 3));
    }

    private void drawLamps(Graphics2D g2, double len, double bh) {
        g2.setColor(new Color(254, 240, 138));
        g2.fill(new Rectangle2D.Double(len / 2 - 3.5, -bh + 2, 3, 4));
        g2.fill(new Rectangle2D.Double(len / 2 - 3.5, bh - 6, 3, 4));
        g2.setColor(new Color(239, 68, 68));
        g2.fill(new Rectangle2D.Double(-len / 2 + 0.5, -bh + 2, 2.5, 4));
        g2.fill(new Rectangle2D.Double(-len / 2 + 0.5, bh - 6, 2.5, 4));
    }

    private void drawCar(Graphics2D g2, double len, double br, Color base) {
        double bh = br / 2 - 2;
        drawWheelPair(g2, -len * 0.28, bh, 8);
        drawWheelPair(g2, len * 0.28, bh, 8);
        fillBody(g2, -len / 2, len, bh, base, darken(base, 0.55), 1.2f, 10);

        g2.setColor(darken(base, 0.80));
        g2.fill(new RoundRectangle2D.Double(-len * 0.20, -bh + 3, len * 0.36, 2 * bh - 6, 5, 5));
        fillGlass(g2, len * 0.16, -bh + 4, len * 0.14, 2 * bh - 8);
        fillGlass(g2, -len * 0.30, -bh + 5, len * 0.09, 2 * bh - 10);
        drawLamps(g2, len, bh);
    }

    private void drawMotorcycle(Graphics2D g2, double len, double br) {
        // Roda depan dan belakang
        g2.setColor(new Color(17, 24, 39));
        g2.fill(new RoundRectangle2D.Double(-len * 0.30 - 4.5, -1.8, 9, 3.6, 3, 3));
        g2.fill(new RoundRectangle2D.Double(len * 0.34 - 4.5, -1.8, 9, 3.6, 3, 3));

        // Rangka
        g2.setColor(new Color(100, 116, 139));
        g2.setStroke(new BasicStroke(2f));
        g2.draw(new Line2D.Double(-len * 0.30, 0, len * 0.34, 0));

        // Lengan pengendara dan stang
        g2.setColor(darken(COLOR_MOTOR, 0.7));
        g2.setStroke(new BasicStroke(2f));
        g2.draw(new Line2D.Double(len * 0.02, -5, len * 0.26, -7.5));
        g2.draw(new Line2D.Double(len * 0.02, 5, len * 0.26, 7.5));
        g2.setColor(new Color(30, 41, 59));
        g2.setStroke(new BasicStroke(2.4f));
        g2.draw(new Line2D.Double(len * 0.26, -8.5, len * 0.26, 8.5));

        // Badan pengendara
        Ellipse2D torso = new Ellipse2D.Double(-len * 0.04 - 4.5, -7, 9, 14);
        g2.setPaint(new GradientPaint(0f, -7f, lighten(COLOR_MOTOR, 0.3), 0f, 7f, COLOR_MOTOR));
        g2.fill(torso);
        g2.setColor(darken(COLOR_MOTOR, 0.55));
        g2.setStroke(new BasicStroke(1.1f));
        g2.draw(torso);

        // Helm
        g2.setColor(new Color(15, 23, 42));
        g2.fill(new Ellipse2D.Double(len * 0.06 - 3.5, -3.5, 7, 7));
        g2.setColor(new Color(255, 255, 255, 170));
        g2.fill(new Ellipse2D.Double(len * 0.06 - 0.5, -2.4, 2.2, 2.2));

        // Lampu depan dan belakang
        g2.setColor(new Color(254, 240, 138));
        g2.fill(new Rectangle2D.Double(len / 2 - 2.5, -1.5, 2.5, 3));
        g2.setColor(new Color(239, 68, 68));
        g2.fill(new Rectangle2D.Double(-len / 2, -1.5, 2, 3));
    }

    private void drawTruck(Graphics2D g2, double len, double br) {
        double bh = br / 2 - 2;
        drawWheelPair(g2, -len * 0.36, bh, 8);
        drawWheelPair(g2, -len * 0.18, bh, 8);
        drawWheelPair(g2, len * 0.34, bh, 8);

        // Bak muatan
        Color cargo = lighten(COLOR_TRUCK, 0.45);
        fillBody(g2, -len / 2, len * 0.62, bh, cargo, darken(COLOR_TRUCK, 0.55), 1.2f, 4);
        g2.setColor(darken(cargo, 0.78));
        g2.setStroke(new BasicStroke(1f));
        for (double px = -len * 0.36; px < len * 0.10; px += len * 0.15) {
            g2.draw(new Line2D.Double(px, -bh + 2, px, bh - 2));
        }

        // Kabin
        fillBody(g2, len * 0.14, len * 0.36, bh - 1, COLOR_TRUCK, darken(COLOR_TRUCK, 0.55), 1.2f, 7);
        g2.setColor(darken(COLOR_TRUCK, 0.80));
        g2.fill(new RoundRectangle2D.Double(len * 0.16, -bh + 3.5, len * 0.16, 2 * bh - 7, 4, 4));
        fillGlass(g2, len * 0.34, -bh + 4, len * 0.10, 2 * bh - 8);
        drawLamps(g2, len, bh - 1);
    }

    private void drawLightBar(Graphics2D g2, double x, double bh, boolean active) {
        boolean phase = (System.currentTimeMillis() / 350) % 2 == 0;
        Color redLamp = active ? (phase ? new Color(255, 60, 60) : new Color(130, 30, 30)) : new Color(120, 120, 120);
        Color blueLamp = active ? (phase ? new Color(30, 50, 110) : new Color(70, 140, 255)) : new Color(100, 100, 100);

        if (active) {
            g2.setColor(phase ? new Color(255, 60, 60, 70) : new Color(70, 140, 255, 70));
            double haloY = phase ? -bh * 0.5 : bh * 0.5;
            g2.fill(new Ellipse2D.Double(x + 1.5 - 8, haloY - 8, 16, 16));
        }

        double h = bh - 3;
        g2.setColor(redLamp);
        g2.fill(new Rectangle2D.Double(x, -h, 3.5, h));
        g2.setColor(blueLamp);
        g2.fill(new Rectangle2D.Double(x, 0, 3.5, h));
        g2.setColor(new Color(15, 23, 42, 200));
        g2.setStroke(new BasicStroke(0.8f));
        g2.draw(new Rectangle2D.Double(x, -h, 3.5, 2 * h));
    }

    private void drawAmbulance(Graphics2D g2, double len, double br, boolean sirenActive) {
        double bh = br / 2 - 2;
        drawWheelPair(g2, -len * 0.28, bh, 8);
        drawWheelPair(g2, len * 0.28, bh, 8);
        fillBody(g2, -len / 2, len, bh, new Color(248, 250, 252), COLOR_EMERGENCY, 1.8f, 8);

        // Atap ruang pasien dengan palang merah
        g2.setColor(new Color(226, 232, 240));
        g2.fill(new RoundRectangle2D.Double(-len * 0.44, -bh + 3, len * 0.50, 2 * bh - 6, 4, 4));
        g2.setColor(COLOR_EMERGENCY);
        g2.fill(new Rectangle2D.Double(-len * 0.19 - 4.5, -1.5, 9, 3));
        g2.fill(new Rectangle2D.Double(-len * 0.19 - 1.5, -4.5, 3, 9));

        fillGlass(g2, len * 0.18, -bh + 4, len * 0.13, 2 * bh - 8);
        drawLightBar(g2, len * 0.08, bh, sirenActive);
        drawLamps(g2, len, bh);
    }

    private void drawFireTruck(Graphics2D g2, double len, double br, boolean sirenActive) {
        double bh = br / 2 - 2;
        drawWheelPair(g2, -len * 0.28, bh, 8);
        drawWheelPair(g2, len * 0.28, bh, 8);
        fillBody(g2, -len / 2, len, bh, new Color(210, 32, 32), Color.WHITE, 1.6f, 8);

        // Tangga di bagian atas
        g2.setColor(new Color(226, 232, 240));
        g2.setStroke(new BasicStroke(1.8f));
        g2.draw(new Line2D.Double(-len * 0.44, -3.5, len * 0.04, -3.5));
        g2.draw(new Line2D.Double(-len * 0.44, 3.5, len * 0.04, 3.5));
        g2.setStroke(new BasicStroke(1f));
        for (double px = -len * 0.42; px <= len * 0.03; px += 3.6) {
            g2.draw(new Line2D.Double(px, -3.5, px, 3.5));
        }

        fillGlass(g2, len * 0.18, -bh + 4, len * 0.13, 2 * bh - 8);
        drawLightBar(g2, len * 0.08, bh, sirenActive);
        drawLamps(g2, len, bh);
    }

    private void drawPoliceCar(Graphics2D g2, double len, double br, boolean sirenActive) {
        double bh = br / 2 - 2;
        drawWheelPair(g2, -len * 0.28, bh, 8);
        drawWheelPair(g2, len * 0.28, bh, 8);
        fillBody(g2, -len / 2, len, bh, new Color(30, 64, 175), Color.WHITE, 1.6f, 10);

        g2.setColor(new Color(241, 245, 249));
        g2.fill(new RoundRectangle2D.Double(-len * 0.12, -bh + 1.5, len * 0.26, 2 * bh - 3, 3, 3));
        fillGlass(g2, len * 0.16, -bh + 4, len * 0.14, 2 * bh - 8);
        fillGlass(g2, -len * 0.30, -bh + 5, len * 0.09, 2 * bh - 10);
        drawLightBar(g2, -len * 0.04, bh, sirenActive);
        drawLamps(g2, len, bh);
    }

    private void drawOverflowBadge(Graphics2D g2, String text, int x, int y) {
        g2.setColor(new Color(15, 23, 42, 210));
        g2.fillRoundRect(x, y, 28, 16, 6, 6);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.drawString(text, x + 5, y + 12);
    }

    private void drawEmergencyBanner(Graphics2D g2, int w) {
        if (!intersection.isEmergencyMode()) {
            return;
        }
        int bannerW = 310;
        int bannerH = 30;
        int x = (w - bannerW) / 2;
        int y = 10;

        g2.setColor(COLOR_EMERGENCY);
        g2.fillRoundRect(x, y, bannerW, bannerH, 10, 10);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(x, y, bannerW, bannerH, 10, 10);

        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        String msg = "EMERGENCY PREEMPTION AKTIF";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(msg, x + (bannerW - fm.stringWidth(msg)) / 2, y + 19);
    }

    private void drawLegend(Graphics2D g2, int w, int h) {
        int barW = 360;
        int barH = 26;
        int x = (w - barW) / 2;
        int y = h - 34;

        g2.setColor(new Color(255, 255, 255, 225));
        g2.fillRoundRect(x, y, barW, barH, 8, 8);
        g2.setColor(new Color(148, 163, 184));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(x, y, barW, barH, 8, 8);

        drawLegendItem(g2, COLOR_MOTOR, "Motor (0.5)", x + 12, y + 7);
        drawLegendItem(g2, COLOR_CAR, "Mobil (1.0)", x + 98, y + 7);
        drawLegendItem(g2, COLOR_TRUCK, "Truk (2.0)", x + 184, y + 7);
        drawLegendItem(g2, COLOR_EMERGENCY, "Darurat (1.5)", x + 270, y + 7);
    }

    private void drawLegendItem(Graphics2D g2, Color color, String label, int x, int y) {
        g2.setColor(color);
        g2.fillRoundRect(x, y, 12, 12, 3, 3);
        g2.setColor(new Color(30, 41, 59));
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.drawString(label, x + 16, y + 10);
    }
}
