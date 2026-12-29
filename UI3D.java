package hospital;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Reusable Swing visual & animation components styled with the
 * Ocean Navy & Sky Blue clinical palette.
 */
public final class UI3D {

    private UI3D() {}

    // =============================================================== Theme
    // Exact Ocean / Steel-Blue palette from user reference swatch
    public static final Color NAVY = new Color(0, 29, 57);          // #001D39
    public static final Color OCEAN = new Color(10, 65, 116);       // #0A4174
    public static final Color STEEL = new Color(73, 118, 159);      // #49769F
    public static final Color TEAL_BLUE = new Color(78, 142, 162);  // #4E8EA2
    public static final Color MIST = new Color(110, 162, 179);      // #6EA2B3
    public static final Color SKY = new Color(123, 189, 232);       // #7BBDE8
    public static final Color ICE = new Color(189, 216, 233);       // #BDD8E9

    public static final Color PRIMARY_DARK = NAVY;
    public static final Color PRIMARY = OCEAN;
    public static final Color PRIMARY_BRIGHT = STEEL;
    public static final Color ACCENT = TEAL_BLUE;
    public static final Color BG = ICE;                             // #BDD8E9 canvas
    public static final Color CARD = new Color(248, 251, 254);      // Crisp cool white
    public static final Color CARD_TINT = new Color(235, 243, 249); // Soft ice striping
    public static final Color CARD_BORDER = MIST;                   // #6EA2B3
    public static final Color TEXT_DARK = NAVY;
    public static final Color TEXT_MUTED = STEEL;
    public static final Color DANGER = new Color(165, 58, 66);      // Muted crimson
    public static final Color SECONDARY = TEAL_BLUE;

    // ================================================= Static Centered Header
    /** Clean static header with centered title and zero motion. */
    public static class HeaderPanel extends JPanel {

        public HeaderPanel() {
            setPreferredSize(new Dimension(0, 78));
            setOpaque(false);
        }

        public void stop() {
            // Static header has no running timer
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int w = getWidth();
            int h = getHeight();

            // Calm midnight-navy to ocean-blue gradient
            GradientPaint bg = new GradientPaint(0, 0, NAVY, 0, h, OCEAN);
            g2.setPaint(bg);
            g2.fillRect(0, 0, w, h);

            // Subtle sky-blue bottom border rule
            g2.setColor(SKY);
            g2.fillRect(0, h - 3, w, 3);

            // Centered static title
            String title = "Hospital Management System";
            g2.setFont(new Font("SansSerif", Font.BOLD, 27));
            FontMetrics fmTitle = g2.getFontMetrics();
            int tx = (w - fmTitle.stringWidth(title)) / 2;
            g2.setColor(new Color(0, 15, 32, 95));
            g2.drawString(title, tx, 41);
            g2.setColor(Color.WHITE);
            g2.drawString(title, tx, 39);

            // Centered static subtitle
            String sub = "Patients  \u2022  Doctors  \u2022  Appointments  \u2022  Billing";
            g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
            FontMetrics fmSub = g2.getFontMetrics();
            int sx = (w - fmSub.stringWidth(sub)) / 2;
            g2.setColor(ICE);
            g2.drawString(sub, sx, 60);

            g2.dispose();
        }
    }

    // ================================================== Photo Feature Card
    /**
     * Rounded photographic dashboard card inspired by modern clinical UI:
     * real photo background, smooth dark-navy bottom overlay, live count pill,
     * title + subtitle on bottom-left, circular white arrow button on bottom-right,
     * subtle 3D elevation + zoom on hover, and click-to-open navigation.
     */
    public static class PhotoFeatureCard extends JPanel {
        private final String caption;
        private final Color fallbackAccent;
        private final BufferedImage photo;
        private final Runnable onOpen;

        private int targetValue = 0;
        private double displayedValue = 0;
        private String subtitle = "";
        private String badgeLabel = "";

        private boolean hovered = false;
        private double hoverT = 0.0;
        private double mouseNx = 0.5, mouseNy = 0.5;
        private double tiltX = 0, tiltY = 0;
        private double targetTiltX = 0, targetTiltY = 0;

        private double entrance = 0.0;
        private long entranceStartNs = System.nanoTime();
        private final int entranceDelayMs;
        private final Timer timer;

        public PhotoFeatureCard(String caption, String imageResource, Color fallbackAccent,
                                int entranceDelayMs, Runnable onOpen) {
            this.caption = caption;
            this.fallbackAccent = fallbackAccent;
            this.entranceDelayMs = entranceDelayMs;
            this.onOpen = onOpen;
            this.photo = loadImage(imageResource);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    updateMouse(e);
                }

                @Override
                public void mouseMoved(MouseEvent e) {
                    hovered = true;
                    updateMouse(e);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    targetTiltX = 0;
                    targetTiltY = 0;
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (PhotoFeatureCard.this.onOpen != null) {
                        PhotoFeatureCard.this.onOpen.run();
                    }
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);

            timer = new Timer(18, e -> tick());
            timer.start();
        }

        private void updateMouse(MouseEvent e) {
            int w = Math.max(1, getWidth());
            int h = Math.max(1, getHeight());
            mouseNx = Math.max(0.0, Math.min(1.0, e.getX() / (double) w));
            mouseNy = Math.max(0.0, Math.min(1.0, e.getY() / (double) h));
            targetTiltY = (mouseNx - 0.5) * 1.0;
            targetTiltX = (0.5 - mouseNy) * 1.0;
        }

        public void setData(int value, String subtitle, String badgeLabel) {
            this.targetValue = value;
            this.subtitle = subtitle;
            this.badgeLabel = badgeLabel;
        }

        public void triggerEntrance() {
            entrance = 0.0;
            entranceStartNs = System.nanoTime();
        }

        public void stop() {
            timer.stop();
        }

        private void tick() {
            double elapsedMs = (System.nanoTime() - entranceStartNs) / 1_000_000.0 - entranceDelayMs;
            if (elapsedMs <= 0) {
                entrance = 0.0;
            } else {
                double t = Math.min(1.0, elapsedMs / 460.0);
                entrance = easeOutBack(t);
            }

            double targetHover = hovered ? 1.0 : 0.0;
            hoverT += (targetHover - hoverT) * 0.16;
            tiltX += (targetTiltX - tiltX) * 0.14;
            tiltY += (targetTiltY - tiltY) * 0.14;

            displayedValue += (targetValue - displayedValue) * 0.2;
            if (Math.abs(targetValue - displayedValue) < 0.02) displayedValue = targetValue;

            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (entrance <= 0.01) return;

            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);

            int w = getWidth();
            int h = getHeight();
            int padX = 10;
            int padY = 10;
            double cw = w - padX * 2;
            double ch = h - padY * 2;
            double cx = w / 2.0;
            double cy = h / 2.0;

            double popOffset = (1.0 - Math.min(1.0, entrance)) * 18.0;
            double liftY = -3.0 * hoverT;
            double scale = 0.90 + 0.10 * entrance;

            // Subtle 3D tilt transform
            double shearY = tiltY * 0.018;
            double shearX = -tiltX * 0.014;

            // Soft layered navy drop shadow
            double shShiftX = -tiltY * 5.0;
            double shShiftY = 5.0 + 4.0 * hoverT;
            int shAlpha = hovered ? 52 : 34;
            for (int i = 3; i >= 1; i--) {
                Graphics2D sg = (Graphics2D) g2.create();
                sg.translate(cx + shShiftX, cy + popOffset + liftY + shShiftY + i * 1.4);
                sg.scale(scale, scale);
                sg.shear(shearX * 0.4, shearY * 0.4);
                sg.setColor(new Color(0, 29, 57, shAlpha / i));
                sg.fill(new RoundRectangle2D.Double(-cw / 2 - i, -ch / 2 - i,
                        cw + i * 2, ch + i * 2, 24, 24));
                sg.dispose();
            }

            // Card container transform
            g2.translate(cx, cy + popOffset + liftY);
            g2.scale(scale, scale);
            g2.shear(shearX, shearY);

            double x = -cw / 2.0;
            double y = -ch / 2.0;
            RoundRectangle2D cardClip = new RoundRectangle2D.Double(x, y, cw, ch, 22, 22);

            g2.setClip(cardClip);

            // Photo background (cover fit + smooth hover zoom)
            if (photo != null) {
                double zoom = 1.0 + 0.06 * hoverT;
                double imgRatio = photo.getWidth() / (double) photo.getHeight();
                double boxRatio = cw / ch;
                double drawW, drawH;
                if (imgRatio > boxRatio) {
                    drawH = ch * zoom;
                    drawW = drawH * imgRatio;
                } else {
                    drawW = cw * zoom;
                    drawH = drawW / imgRatio;
                }
                double panX = (mouseNx - 0.5) * -8.0 * hoverT;
                double panY = (mouseNy - 0.5) * -6.0 * hoverT;
                int ix = (int) Math.round(-drawW / 2.0 + panX);
                int iy = (int) Math.round(-drawH / 2.0 + panY);
                g2.drawImage(photo, ix, iy, (int) Math.round(drawW), (int) Math.round(drawH), null);
            } else {
                GradientPaint fb = new GradientPaint((float) x, (float) y, fallbackAccent,
                        (float) (x + cw), (float) (y + ch), OCEAN);
                g2.setPaint(fb);
                g2.fillRect((int) x, (int) y, (int) cw, (int) ch);
            }

            // Subtle cool-blue tint wash across upper half for unified palette feel
            GradientPaint topTint = new GradientPaint(0, (float) y, new Color(10, 65, 116, 48),
                    0, (float) (y + ch * 0.48), new Color(10, 65, 116, 0));
            g2.setPaint(topTint);
            g2.fillRect((int) x, (int) y, (int) cw, (int) (ch * 0.48));

            // Deep navy gradient overlay at bottom for crisp white text (like reference!)
            GradientPaint scrim = new GradientPaint(
                    0, (float) (y + ch * 0.28), new Color(0, 29, 57, 0),
                    0, (float) (y + ch), new Color(0, 29, 57, 228));
            g2.setPaint(scrim);
            g2.fillRect((int) x, (int) (y + ch * 0.28), (int) cw, (int) (ch * 0.72 + 2));

            g2.setClip(null);

            // Crisp border (brightens to sky blue on hover)
            g2.setColor(hovered ? SKY : new Color(255, 255, 255, 155));
            g2.setStroke(new BasicStroke(hovered ? 2.4f : 1.6f));
            g2.draw(cardClip);

            // Top-left live count pill badge (keeps right-side subjects unobstructed)
            String countText = String.valueOf((int) Math.round(displayedValue));
            String pillText = badgeLabel == null || badgeLabel.isEmpty()
                    ? countText
                    : countText + "  " + badgeLabel;
            g2.setFont(new Font("SansSerif", Font.BOLD, 14));
            FontMetrics fmPill = g2.getFontMetrics();
            int pillW = fmPill.stringWidth(pillText) + 28;
            int pillH = 30;
            int pillX = (int) (x + 18);
            int pillY = (int) (y + 16);
            g2.setColor(new Color(0, 29, 57, 190));
            g2.fillRoundRect(pillX, pillY, pillW, pillH, 15, 15);
            g2.setColor(new Color(123, 189, 232, hovered ? 225 : 140));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(pillX, pillY, pillW, pillH, 15, 15);
            g2.setColor(Color.WHITE);
            g2.drawString(pillText, pillX + 14, pillY + 20);

            // Bottom-left feature title & subtitle
            int textX = (int) (x + 20);
            int titleY = (int) (y + ch - 42);
            g2.setFont(new Font("SansSerif", Font.BOLD, 21));
            g2.setColor(new Color(0, 15, 32, 120));
            g2.drawString(caption, textX, titleY + 2);
            g2.setColor(Color.WHITE);
            g2.drawString(caption, textX, titleY);

            g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
            g2.setColor(ICE);
            String sub = subtitle == null ? "" : subtitle;
            g2.drawString(sub, textX, (int) (y + ch - 20));

            // Bottom-right circular white arrow button (matching reference image!)
            double btnR = 20 + 1.8 * hoverT;
            double btnCx = x + cw - 36;
            double btnCy = y + ch - 34;
            g2.setColor(new Color(0, 29, 57, 85));
            g2.fillOval((int) (btnCx - btnR), (int) (btnCy - btnR + 2), (int) (btnR * 2), (int) (btnR * 2));
            g2.setColor(Color.WHITE);
            g2.fillOval((int) (btnCx - btnR), (int) (btnCy - btnR), (int) (btnR * 2), (int) (btnR * 2));

            // Arrow glyph inside circle (nudges right on hover)
            double ax = btnCx + 2.5 * hoverT;
            double ay = btnCy;
            g2.setColor(OCEAN);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine((int) (ax - 6), (int) ay, (int) (ax + 6), (int) ay);
            g2.drawLine((int) (ax + 1), (int) (ay - 5), (int) (ax + 6), (int) ay);
            g2.drawLine((int) (ax + 1), (int) (ay + 5), (int) (ax + 6), (int) ay);

            g2.dispose();
        }

        private static BufferedImage loadImage(String name) {
            if (name == null) return null;
            try (InputStream is = UI3D.class.getResourceAsStream("/hospital/images/" + name)) {
                if (is != null) return ImageIO.read(is);
            } catch (Exception ignored) {
                // fallback to disk
            }
            try {
                File f = new File("src/hospital/images/" + name);
                if (f.exists()) return ImageIO.read(f);
            } catch (Exception ignored) {
                // fallback gradient will render
            }
            return null;
        }
    }

    // ========================================================= 3D Button
    /** Tactile raised 3D button with crisp white text on Windows Look & Feel. */
    public static class Button3D extends JButton {
        private final Color baseColor;
        private boolean hovered = false;
        private boolean pressed = false;

        public Button3D(String text) {
            this(text, PRIMARY);
        }

        public Button3D(String text, Color baseColor) {
            super(text);
            this.baseColor = baseColor;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setForeground(Color.WHITE);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(4, 12, 6, 12));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    pressed = true;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width + 6, Math.max(29, Math.min(31, d.height + 2)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);

            int w = getWidth();
            int h = getHeight();
            int depth = 3;
            int pressOffset = pressed ? depth : 0;

            Color lipColor = darker(baseColor, 0.30f);
            Color topFace = hovered ? brighter(baseColor, 0.14f) : baseColor;
            Color botFace = hovered ? baseColor : darker(baseColor, 0.10f);

            g2.setColor(lipColor);
            g2.fillRoundRect(0, depth, w, h - depth, 10, 10);

            GradientPaint gp = new GradientPaint(0, pressOffset, topFace, 0, h - depth + pressOffset, botFace);
            g2.setPaint(gp);
            g2.fillRoundRect(0, pressOffset, w, h - depth, 10, 10);

            g2.setColor(new Color(255, 255, 255, hovered ? 85 : 46));
            g2.drawLine(8, pressOffset + 1, w - 8, pressOffset + 1);

            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int tx = (w - fm.stringWidth(getText())) / 2;
            int ty = pressOffset + (h - depth - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(new Color(0, 20, 42, 65));
            g2.drawString(getText(), tx, ty + 1);
            g2.setColor(Color.WHITE);
            g2.drawString(getText(), tx, ty);

            g2.dispose();
        }
    }

    // ================================================== Rounded Card Panel
    /** Clean cool-white rounded card with soft navy shadow and mist border. */
    public static class RoundedCardPanel extends JPanel {
        private final Color bgColor;

        public RoundedCardPanel(Color bgColor) {
            this.bgColor = bgColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(new Color(0, 29, 57, 26));
            g2.fillRoundRect(2, 4, w - 4, h - 5, 16, 16);
            g2.setColor(bgColor);
            g2.fillRoundRect(0, 0, w - 3, h - 4, 16, 16);
            g2.setColor(CARD_BORDER);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(0, 0, w - 4, h - 5, 16, 16);
            g2.dispose();
        }
    }

    // ============================================ 3D Cube Tabbed Container
    /**
     * Modern navigation tab bar with smoothly gliding active pill indicator
     * and 3D cube-fold perspective transitions between panels.
     */
    public static class AnimatedTabbedPane3D extends JPanel {
        private final List<String> titles = new ArrayList<>();
        private final List<JComponent> pages = new ArrayList<>();
        private final List<JButton> tabButtons = new ArrayList<>();

        private final TabBarPanel tabBar = new TabBarPanel();
        private final CardLayout cardLayout = new CardLayout();
        private final TransitionPanel contentWrap = new TransitionPanel();
        private final JPanel cardHolder = new JPanel(cardLayout);

        private int currentIndex = 0;
        private int hoveredIndex = -1;
        private Runnable onTabChanged;

        private double indX = 0, indW = 90;
        private final Timer indTimer;

        private BufferedImage fromImg;
        private BufferedImage toImg;
        private double transProgress = 1.0;
        private int transDirection = 1;
        private Timer transTimer;

        public AnimatedTabbedPane3D() {
            super(new BorderLayout());
            setBackground(BG);

            cardHolder.setOpaque(false);
            contentWrap.setLayout(new BorderLayout());
            contentWrap.setOpaque(false);
            contentWrap.add(cardHolder, BorderLayout.CENTER);

            add(tabBar, BorderLayout.NORTH);
            add(contentWrap, BorderLayout.CENTER);

            indTimer = new Timer(16, e -> {
                if (tabButtons.isEmpty()) return;
                JButton active = tabButtons.get(currentIndex);
                double tx = active.getX();
                double tw = active.getWidth();
                if (tw <= 0) return;
                if (Math.abs(indX - tx) < 0.5 && Math.abs(indW - tw) < 0.5) {
                    indX = tx;
                    indW = tw;
                } else {
                    indX += (tx - indX) * 0.24;
                    indW += (tw - indW) * 0.24;
                }
                tabBar.repaint();
            });
            indTimer.start();
        }

        public void setOnTabChanged(Runnable onTabChanged) {
            this.onTabChanged = onTabChanged;
        }

        public int getSelectedIndex() {
            return currentIndex;
        }

        public void addTab(String title, JComponent component) {
            final int index = pages.size();
            titles.add(title);
            pages.add(component);
            cardHolder.add(component, "tab-" + index);

            JButton btn = new JButton(title);
            btn.setContentAreaFilled(false);
            btn.setBorderPainted(false);
            btn.setFocusPainted(false);
            btn.setOpaque(false);
            btn.setFont(new Font("SansSerif", Font.BOLD, 13));
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.setMargin(new Insets(8, 18, 8, 18));
            btn.addActionListener(e -> selectTab(index));
            btn.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hoveredIndex = index;
                    tabBar.repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    if (hoveredIndex == index) hoveredIndex = -1;
                    tabBar.repaint();
                }
            });
            tabButtons.add(btn);
            tabBar.add(btn);

            if (index == 0) {
                cardLayout.show(cardHolder, "tab-0");
            }
            updateTabColors();
        }

        public void selectTab(int targetIndex) {
            if (targetIndex < 0 || targetIndex >= pages.size() || targetIndex == currentIndex) return;
            if (transTimer != null && transTimer.isRunning()) {
                transTimer.stop();
                cardHolder.setVisible(true);
            }

            int w = contentWrap.getWidth();
            int h = contentWrap.getHeight();
            transDirection = targetIndex > currentIndex ? 1 : -1;

            if (w > 20 && h > 20 && isShowing()) {
                fromImg = capture(cardHolder, w, h);
                cardLayout.show(cardHolder, "tab-" + targetIndex);
                cardHolder.doLayout();
                pages.get(targetIndex).setSize(w, h);
                pages.get(targetIndex).validate();
                toImg = capture(cardHolder, w, h);

                currentIndex = targetIndex;
                updateTabColors();
                transProgress = 0.0;
                cardHolder.setVisible(false);

                final long start = System.nanoTime();
                final double durationMs = 290.0;
                transTimer = new Timer(15, e -> {
                    double t = (System.nanoTime() - start) / 1_000_000.0 / durationMs;
                    if (t >= 1.0) {
                        transProgress = 1.0;
                        transTimer.stop();
                        fromImg = null;
                        toImg = null;
                        cardHolder.setVisible(true);
                        if (onTabChanged != null) onTabChanged.run();
                    } else {
                        transProgress = easeInOutCubic(t);
                    }
                    contentWrap.repaint();
                });
                transTimer.start();
            } else {
                currentIndex = targetIndex;
                cardLayout.show(cardHolder, "tab-" + targetIndex);
                updateTabColors();
                if (onTabChanged != null) onTabChanged.run();
            }
        }

        public void stop() {
            indTimer.stop();
            if (transTimer != null) transTimer.stop();
        }

        private void updateTabColors() {
            for (int i = 0; i < tabButtons.size(); i++) {
                tabButtons.get(i).setForeground(i == currentIndex ? Color.WHITE : NAVY);
            }
            tabBar.repaint();
        }

        private BufferedImage capture(Component c, int w, int h) {
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            g2.setColor(BG);
            g2.fillRect(0, 0, w, h);
            c.printAll(g2);
            g2.dispose();
            return img;
        }

        private class TabBarPanel extends JPanel {
            TabBarPanel() {
                super(new FlowLayout(FlowLayout.LEFT, 6, 8));
                setBackground(CARD);
                setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, MIST));
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                enableQuality(g2);

                if (hoveredIndex >= 0 && hoveredIndex != currentIndex && hoveredIndex < tabButtons.size()) {
                    JButton hb = tabButtons.get(hoveredIndex);
                    g2.setColor(new Color(189, 216, 233, 180));
                    g2.fillRoundRect(hb.getX(), hb.getY(), hb.getWidth(), hb.getHeight(), 10, 10);
                }

                if (!tabButtons.isEmpty() && indW > 0) {
                    JButton ab = tabButtons.get(currentIndex);
                    int iy = ab.getY();
                    int ih = ab.getHeight();
                    int ix = (int) Math.round(indX);
                    int iw = (int) Math.round(indW);

                    g2.setColor(NAVY);
                    g2.fillRoundRect(ix, iy + 2, iw, ih, 10, 10);
                    GradientPaint gp = new GradientPaint(ix, iy, STEEL, ix, iy + ih, OCEAN);
                    g2.setPaint(gp);
                    g2.fillRoundRect(ix, iy, iw, ih - 1, 10, 10);
                }
                g2.dispose();
            }
        }

        private class TransitionPanel extends JPanel {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (transProgress >= 1.0 || fromImg == null || toImg == null) return;

                Graphics2D g2 = (Graphics2D) g.create();
                enableQuality(g2);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(BG);
                g2.fillRect(0, 0, w, h);

                double t = transProgress;
                int split = transDirection > 0
                        ? (int) Math.round(w * (1.0 - t))
                        : (int) Math.round(w * t);

                double outScaleX = Math.max(0.01, (transDirection > 0 ? split : w - split) / (double) w);
                double outDepthShrink = 1.0 - 0.10 * t;
                drawFace(g2, fromImg,
                        transDirection > 0 ? 0 : split,
                        outScaleX, outDepthShrink,
                        (float) (0.34 * t));

                double inScaleX = Math.max(0.01, (transDirection > 0 ? w - split : split) / (double) w);
                double inDepthShrink = 0.90 + 0.10 * t;
                drawFace(g2, toImg,
                        transDirection > 0 ? split : 0,
                        inScaleX, inDepthShrink,
                        (float) (0.34 * (1.0 - t)));

                g2.setColor(new Color(123, 189, 232, 165));
                g2.setStroke(new BasicStroke(2f));
                g2.drawLine(split, 0, split, h);

                g2.dispose();
            }

            private void drawFace(Graphics2D g2, BufferedImage img, int x,
                                  double scaleX, double scaleY, float shadeAlpha) {
                int w = getWidth();
                int h = getHeight();
                int drawH = (int) Math.round(h * scaleY);
                int drawY = (h - drawH) / 2;
                int drawW = Math.max(1, (int) Math.round(w * scaleX));

                AffineTransform old = g2.getTransform();
                g2.drawImage(img, x, drawY, drawW, drawH, null);
                if (shadeAlpha > 0.01f) {
                    g2.setColor(new Color(0, 29, 57, Math.min(180, (int) (shadeAlpha * 255))));
                    g2.fillRect(x, drawY, drawW, drawH);
                }
                g2.setTransform(old);
            }
        }
    }

    // ============================================================= Helpers
    public static void enableQuality(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    private static double easeOutBack(double t) {
        double c1 = 1.2;
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3) + c1 * Math.pow(t - 1.0, 2);
    }

    private static double easeInOutCubic(double t) {
        return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
    }

    private static Color brighter(Color c, float amount) {
        int r = clamp((int) (c.getRed() + (255 - c.getRed()) * amount));
        int g = clamp((int) (c.getGreen() + (255 - c.getGreen()) * amount));
        int b = clamp((int) (c.getBlue() + (255 - c.getBlue()) * amount));
        return new Color(r, g, b);
    }

    private static Color darker(Color c, float amount) {
        int r = clamp((int) (c.getRed() * (1f - amount)));
        int g = clamp((int) (c.getGreen() * (1f - amount)));
        int b = clamp((int) (c.getBlue() * (1f - amount)));
        return new Color(r, g, b);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
