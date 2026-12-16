package fr.ensta.tp5.calculator.view;

import fr.ensta.tp5.calculator.model.CalculationEntry;
import fr.ensta.tp5.calculator.theme.ButtonRole;
import fr.ensta.tp5.calculator.theme.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * History rail: a scrollable list of successful calculations (newest first), a
 * count badge, an empty state, and a themed "Clear history" button. Selecting
 * an entry invokes the recall callback and then clears the selection so the
 * same entry can be chosen again.
 */
public final class HistoryPanel extends JPanel {

    private static final int CARD_RADIUS = 26;
    private static final String CARD_EMPTY = "empty";
    private static final String CARD_LIST = "list";

    private final DefaultListModel<CalculationEntry> listModel = new DefaultListModel<>();
    private final JList<CalculationEntry> entryList;
    private final CountBadge countBadge = new CountBadge();
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(contentLayout);
    private final CalcButton clearButton;
    private final Consumer<CalculationEntry> onRecall;
    private int hoverIndex = -1;

    public HistoryPanel(Consumer<CalculationEntry> onRecall) {
        super(new BorderLayout(0, 14));
        this.onRecall = Objects.requireNonNull(onRecall, "onRecall");
        setOpaque(false);
        setPreferredSize(new Dimension(300, 0));
        setBorder(BorderFactory.createEmptyBorder(20, 18, 18, 18));

        entryList = new JList<>(listModel) {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return true;
            }
        };
        entryList.setOpaque(false);
        entryList.setFocusable(true);
        entryList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        entryList.setFixedCellHeight(64);
        entryList.setCellRenderer(new HistoryCellRenderer());
        entryList.getAccessibleContext().setAccessibleName("Calculation history");
        entryList.addListSelectionListener(event -> {
            if (event.getValueIsAdjusting()) {
                return;
            }
            CalculationEntry selected = entryList.getSelectedValue();
            if (selected != null) {
                onRecall.accept(selected);
                SwingUtilities.invokeLater(entryList::clearSelection);
            }
        });
        entryList.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                int index = indexAt(event);
                if (index != hoverIndex) {
                    hoverIndex = index;
                    entryList.repaint();
                }
            }
        });
        entryList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent event) {
                if (hoverIndex != -1) {
                    hoverIndex = -1;
                    entryList.repaint();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(entryList);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.getVerticalScrollBar().setUI(new MinimalScrollBarUI());
        scrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        scrollPane.getVerticalScrollBar().setOpaque(false);

        contentCards.setOpaque(false);
        contentCards.add(buildEmptyState(), CARD_EMPTY);
        contentCards.add(scrollPane, CARD_LIST);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("History");
        title.setFont(ThemeManager.ui(Font.BOLD, 20));
        title.setForeground(ThemeManager.TEXT);
        header.add(title, BorderLayout.WEST);
        header.add(countBadge, BorderLayout.EAST);

        clearButton = new CalcButton("Clear history", ButtonRole.UTILITY, 14, Font.BOLD);
        clearButton.setPreferredSize(new Dimension(0, 40));
        clearButton.setActionCommand("clear-history");
        clearButton.getAccessibleContext().setAccessibleName("Clear history");
        clearButton.addActionListener(event -> clearHistory());

        add(header, BorderLayout.NORTH);
        add(contentCards, BorderLayout.CENTER);
        add(clearButton, BorderLayout.SOUTH);

        updateEmptyState();
    }

    /** Adds a calculation to the top of the list. */
    public void addEntry(CalculationEntry entry) {
        Objects.requireNonNull(entry, "entry");
        listModel.add(0, entry);
        updateEmptyState();
        SwingUtilities.invokeLater(() -> {
            if (!listModel.isEmpty()) {
                entryList.ensureIndexIsVisible(0);
            }
        });
    }

    /** Removes every history entry. */
    public void clearHistory() {
        if (listModel.isEmpty()) {
            return;
        }
        listModel.clear();
        hoverIndex = -1;
        updateEmptyState();
    }

    private void updateEmptyState() {
        boolean empty = listModel.isEmpty();
        int count = listModel.size();
        countBadge.setText(count + (count == 1 ? " entry" : " entries"));
        clearButton.setEnabled(!empty);
        contentLayout.show(contentCards, empty ? CARD_EMPTY : CARD_LIST);
        contentCards.revalidate();
        contentCards.repaint();
    }

    private int indexAt(MouseEvent event) {
        int index = entryList.locationToIndex(event.getPoint());
        if (index < 0) {
            return -1;
        }
        Rectangle bounds = entryList.getCellBounds(index, index);
        return bounds != null && bounds.contains(event.getPoint()) ? index : -1;
    }

    private JPanel buildEmptyState() {
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setOpaque(false);

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        EmptyGlyph glyph = new EmptyGlyph();
        glyph.setAlignmentX(Component.CENTER_ALIGNMENT);
        stack.add(glyph);
        stack.add(Box.createVerticalStrut(14));

        JLabel headline = new JLabel("Nothing saved yet");
        headline.setFont(ThemeManager.ui(Font.BOLD, 15));
        headline.setForeground(ThemeManager.TEXT);
        headline.setAlignmentX(Component.CENTER_ALIGNMENT);
        stack.add(headline);
        stack.add(Box.createVerticalStrut(6));

        JLabel lineOne = new JLabel("Results you calculate appear here.");
        lineOne.setFont(ThemeManager.ui(Font.PLAIN, 12));
        lineOne.setForeground(ThemeManager.MUTED);
        lineOne.setAlignmentX(Component.CENTER_ALIGNMENT);
        stack.add(lineOne);
        stack.add(Box.createVerticalStrut(2));

        JLabel lineTwo = new JLabel("Select one to reuse its result.");
        lineTwo.setFont(ThemeManager.ui(Font.PLAIN, 12));
        lineTwo.setForeground(ThemeManager.MUTED);
        lineTwo.setAlignmentX(Component.CENTER_ALIGNMENT);
        stack.add(lineTwo);

        empty.add(stack);
        return empty;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        ThemeManager.paintCard(g2, getWidth(), getHeight(), CARD_RADIUS, ThemeManager.PANEL, ThemeManager.LINE);
        g2.dispose();
        super.paintComponent(graphics);
    }

    /** Rounded count pill in the header. */
    private static final class CountBadge extends JComponent {

        private String text = "0 entries";

        private CountBadge() {
            setFont(ThemeManager.ui(Font.BOLD, 12));
        }

        private void setText(String text) {
            this.text = text;
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics metrics = getFontMetrics(getFont());
            return new Dimension(metrics.stringWidth(text) + 22, 26);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            ThemeManager.enableAntialiasing(g2);
            g2.setColor(ThemeManager.RAISED);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 26, 26);
            g2.setColor(ThemeManager.LINE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 26, 26);
            g2.setFont(getFont());
            FontMetrics metrics = g2.getFontMetrics();
            g2.setColor(ThemeManager.MUTED);
            int x = (getWidth() - metrics.stringWidth(text)) / 2;
            int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.drawString(text, x, y);
            g2.dispose();
        }
    }

    /** Small decorative "=" mark for the empty state. */
    private static final class EmptyGlyph extends JComponent {

        private EmptyGlyph() {
            setPreferredSize(new Dimension(46, 46));
            setMaximumSize(new Dimension(46, 46));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            ThemeManager.enableAntialiasing(g2);
            g2.setColor(ThemeManager.RAISED);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(ThemeManager.LINE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(ThemeManager.PERIWINKLE);
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int left = 14;
            int right = getWidth() - 15;
            int middle = getHeight() / 2;
            g2.drawLine(left, middle - 5, right, middle - 5);
            g2.drawLine(left, middle + 5, right, middle + 5);
            g2.dispose();
        }
    }

    /** Renders one history entry as a rounded, hoverable row. */
    private final class HistoryCellRenderer extends JPanel implements ListCellRenderer<CalculationEntry> {

        private final JLabel expressionLabel = new JLabel();
        private final JLabel resultLabel = new JLabel();
        private boolean selected;
        private boolean focused;
        private int cellIndex = -1;

        private HistoryCellRenderer() {
            super(new GridLayout(2, 1, 0, 1));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
            expressionLabel.setFont(ThemeManager.mono(Font.PLAIN, 12));
            resultLabel.setFont(ThemeManager.mono(Font.BOLD, 17));
            add(expressionLabel);
            add(resultLabel);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends CalculationEntry> list, CalculationEntry value,
                                                      int index, boolean isSelected, boolean cellHasFocus) {
            selected = isSelected;
            focused = cellHasFocus && list.isFocusOwner();
            cellIndex = index;
            expressionLabel.setText(value.expression());
            resultLabel.setText("= " + value.result());
            expressionLabel.setForeground(isSelected
                    ? ThemeManager.mix(ThemeManager.TEXT, ThemeManager.PERIWINKLE, 0.22f)
                    : ThemeManager.MUTED);
            resultLabel.setForeground(ThemeManager.TEXT);
            getAccessibleContext().setAccessibleName(value.formatted());
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            ThemeManager.enableAntialiasing(g2);
            int pad = 3;
            int width = getWidth() - pad * 2 - 1;
            int height = getHeight() - pad * 2 - 1;
            if (width > 0 && height > 0) {
                Color fill = ThemeManager.ROW;
                if (selected) {
                    fill = ThemeManager.ROW_SELECTED;
                } else if (cellIndex == hoverIndex) {
                    fill = ThemeManager.ROW_HOVER;
                }
                g2.setColor(fill);
                g2.fillRoundRect(pad, pad, width, height, 16, 16);
                if (selected) {
                    g2.setStroke(new BasicStroke(focused ? 2f : 1.3f));
                    g2.setColor(focused ? ThemeManager.FOCUS_RING : ThemeManager.PERIWINKLE);
                    g2.drawRoundRect(pad, pad, width, height, 16, 16);
                }
            }
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Thin, buttonless scrollbar that matches the history card. */
    private static final class MinimalScrollBarUI extends BasicScrollBarUI {

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton button = new JButton();
            Dimension zero = new Dimension(0, 0);
            button.setPreferredSize(zero);
            button.setMinimumSize(zero);
            button.setMaximumSize(zero);
            return button;
        }

        @Override
        protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
            // The card itself is the track.
        }

        @Override
        protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
            if (bounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) graphics.create();
            ThemeManager.enableAntialiasing(g2);
            g2.setColor(isThumbRollover()
                    ? ThemeManager.mix(ThemeManager.SCROLL_THUMB, ThemeManager.TEXT, 0.18f)
                    : ThemeManager.SCROLL_THUMB);
            int inset = 2;
            g2.fillRoundRect(bounds.x + inset, bounds.y + inset,
                    Math.max(2, bounds.width - inset * 2), Math.max(2, bounds.height - inset * 2), 8, 8);
            g2.dispose();
        }

        @Override
        protected Dimension getMinimumThumbSize() {
            return new Dimension(8, 36);
        }
    }
}
