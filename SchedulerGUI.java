import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/**
 * SchedulerGUI.java
 * Main GUI class for the AI-Based CPU Scheduler.
 * Provides input, scheduling controls, Gantt chart display, and comparison table.
 */
public class SchedulerGUI extends JFrame {

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final Color BG_DARK    = new Color(13, 17, 28);
    private static final Color BG_PANEL   = new Color(20, 26, 42);
    private static final Color BG_CARD    = new Color(28, 35, 55);
    private static final Color ACCENT     = new Color(99, 179, 237);
    private static final Color ACCENT2    = new Color(104, 211, 145);
    private static final Color GOLD       = new Color(246, 200, 85);
    private static final Color TEXT_MAIN  = new Color(220, 228, 245);
    private static final Color TEXT_DIM   = new Color(130, 145, 175);
    private static final Color BTN_ADD    = new Color(56, 161, 105);
    private static final Color BTN_RUN    = new Color(66, 133, 244);
    private static final Color BTN_RESET  = new Color(160, 70, 70);
    private static final Color TABLE_HDR  = new Color(36, 44, 70);
    private static final Color TABLE_ROW1 = new Color(22, 28, 46);
    private static final Color TABLE_ROW2 = new Color(26, 33, 54);
    private static final Color BEST_ALGO  = new Color(68, 85, 40);

    // ── State ─────────────────────────────────────────────────────────────────
    private final Scheduler scheduler = new Scheduler();
    private final List<Process> processList = new ArrayList<>();
    private int nextPid = 1;
    private ScheduleResult lastResult;

    // ── Input table ───────────────────────────────────────────────────────────
    private DefaultTableModel inputModel;
    private JTable inputTable;

    // ── Result tables ─────────────────────────────────────────────────────────
    private DefaultTableModel resultModel;
    private JTable resultTable;

    // ── Comparison table ──────────────────────────────────────────────────────
    private DefaultTableModel compModel;
    private JTable compTable;

    // ── Gantt ─────────────────────────────────────────────────────────────────
    private GanttChartPanel ganttPanel;
    private JLabel ganttAlgoLabel;

    // ── Algorithm selector ────────────────────────────────────────────────────
    private JComboBox<String> algoCombo;

    // ── Status ────────────────────────────────────────────────────────────────
    private JLabel statusLabel;

    // ─────────────────────────────────────────────────────────────────────────
    // Constructor / Bootstrap
    // ─────────────────────────────────────────────────────────────────────────

    public SchedulerGUI() {
        setTitle("AI CPU Scheduler");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1150, 820);
        setMinimumSize(new Dimension(900, 700));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_DARK);
        setLayout(new BorderLayout(0, 0));

        add(buildHeader(),       BorderLayout.NORTH);
        add(buildCenter(),       BorderLayout.CENTER);
        add(buildStatusBar(),    BorderLayout.SOUTH);

        setVisible(true);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Header
    // ─────────────────────────────────────────────────────────────────────────

    private JPanel buildHeader() {
        JPanel hdr = new JPanel(new BorderLayout());
        hdr.setBackground(BG_PANEL);
        hdr.setBorder(new MatteBorder(0, 0, 2, 0, ACCENT));

        // Left: title
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 12));
        left.setOpaque(false);

        JLabel icon = new JLabel("⚙");
        icon.setFont(new Font("SansSerif", Font.PLAIN, 28));
        icon.setForeground(ACCENT);

        JLabel title = new JLabel("AI CPU Scheduler");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(TEXT_MAIN);

        JLabel subtitle = new JLabel("  —  Exponential Averaging · FCFS · SJF");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(TEXT_DIM);

        left.add(icon);
        left.add(title);
        left.add(subtitle);

        // Right: algorithm selector + buttons
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        right.setOpaque(false);

        algoCombo = new JComboBox<>(new String[]{"FCFS", "SJF", "AI Scheduler"});
        styleCombo(algoCombo);

        JButton addBtn   = makeButton("＋ Add Process",  BTN_ADD);
        JButton runBtn   = makeButton("▶ Run",           BTN_RUN);
        JButton resetBtn = makeButton("↺ Reset",         BTN_RESET);

        addBtn  .addActionListener(e -> addProcessRow());
        runBtn  .addActionListener(e -> runScheduling());
        resetBtn.addActionListener(e -> resetAll());

        right.add(new JLabel("Algorithm: ") {{setForeground(TEXT_DIM);setFont(new Font("SansSerif",Font.PLAIN,12));}});
        right.add(algoCombo);
        right.add(Box.createHorizontalStrut(8));
        right.add(addBtn);
        right.add(runBtn);
        right.add(resetBtn);

        hdr.add(left,  BorderLayout.WEST);
        hdr.add(right, BorderLayout.EAST);
        return hdr;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Center (split left/right)
    // ─────────────────────────────────────────────────────────────────────────

    private JSplitPane buildCenter() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildLeftPane(), buildRightPane());
        split.setDividerLocation(380);
        split.setDividerSize(6);
        split.setBackground(BG_DARK);
        split.setBorder(null);
        return split;
    }

    // ── Left: input table ─────────────────────────────────────────────────────

    private JPanel buildLeftPane() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(BG_DARK);
        panel.setBorder(new EmptyBorder(12, 12, 12, 6));

        panel.add(sectionLabel("📋 Process Input"), BorderLayout.NORTH);
        panel.add(buildInputTable(),                BorderLayout.CENTER);
        panel.add(buildInputHint(),                 BorderLayout.SOUTH);
        return panel;
    }

    private JScrollPane buildInputTable() {
        String[] cols = {"PID", "Arrival Time", "Burst Time"};
        inputModel = new DefaultTableModel(cols, 0) {
            @Override public Class<?> getColumnClass(int c) { return Integer.class; }
            @Override public boolean  isCellEditable(int r, int c) { return c != 0; }
        };
        inputTable = styledTable(inputModel);
        inputTable.getColumnModel().getColumn(0).setMaxWidth(50);

        JScrollPane sp = scrollPane(inputTable);
        sp.setPreferredSize(new Dimension(340, 300));
        return sp;
    }

    private JLabel buildInputHint() {
        JLabel hint = new JLabel("<html><i>Click 'Add Process' then edit Arrival/Burst cells.</i></html>");
        hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        hint.setForeground(TEXT_DIM);
        hint.setBorder(new EmptyBorder(4, 2, 0, 0));
        return hint;
    }

    // ── Right: tabs ───────────────────────────────────────────────────────────

    private JPanel buildRightPane() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(BG_DARK);
        panel.setBorder(new EmptyBorder(12, 6, 12, 12));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(BG_PANEL);
        tabs.setForeground(TEXT_MAIN);
        tabs.setFont(new Font("SansSerif", Font.BOLD, 12));

        tabs.addTab("📊 Results",     buildResultsTab());
        tabs.addTab("🏆 Comparison",  buildComparisonTab());

        panel.add(buildGanttSection(), BorderLayout.NORTH);
        panel.add(tabs,                BorderLayout.CENTER);
        return panel;
    }

    // ── Gantt section ─────────────────────────────────────────────────────────

    private JPanel buildGanttSection() {
        JPanel outer = new JPanel(new BorderLayout(0, 6));
        outer.setBackground(BG_DARK);

        ganttAlgoLabel = new JLabel("Gantt Chart");
        ganttAlgoLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        ganttAlgoLabel.setForeground(ACCENT);
        ganttAlgoLabel.setBorder(new EmptyBorder(0, 0, 4, 0));

        ganttPanel = new GanttChartPanel();

        JScrollPane gsp = new JScrollPane(ganttPanel,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        gsp.setBorder(BorderFactory.createLineBorder(new Color(40, 50, 80), 1));
        gsp.setBackground(ganttPanel.getBackground());
        gsp.getViewport().setBackground(ganttPanel.getBackground());
        gsp.setPreferredSize(new Dimension(0, 105));

        outer.add(ganttAlgoLabel, BorderLayout.NORTH);
        outer.add(gsp,            BorderLayout.CENTER);
        outer.setBorder(new EmptyBorder(0, 0, 10, 0));
        return outer;
    }

    // ── Results tab ───────────────────────────────────────────────────────────

    private JPanel buildResultsTab() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(BG_PANEL);
        p.setBorder(new EmptyBorder(10, 10, 10, 10));

        String[] cols = {"PID", "Arrival", "Burst", "Predicted BT", "Start", "Completion", "Turnaround", "Waiting"};
        resultModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        resultTable = styledTable(resultModel);
        p.add(scrollPane(resultTable), BorderLayout.CENTER);
        return p;
    }

    // ── Comparison tab ────────────────────────────────────────────────────────

    private JPanel buildComparisonTab() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(BG_PANEL);
        p.setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel info = new JLabel("<html><i>Runs all three algorithms on current processes and compares.</i></html>");
        info.setFont(new Font("SansSerif", Font.PLAIN, 11));
        info.setForeground(TEXT_DIM);
        info.setBorder(new EmptyBorder(0, 0, 6, 0));

        String[] cols = {"Algorithm", "Avg Waiting Time", "Avg Turnaround Time", "Status"};
        compModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        compTable = styledTable(compModel);
        // Custom renderer to highlight best row
        compTable.setDefaultRenderer(Object.class, new ComparisonRenderer());

        JButton compareBtn = makeButton("🔁 Run Full Comparison", BTN_RUN);
        compareBtn.addActionListener(e -> runComparison());

        p.add(info,               BorderLayout.NORTH);
        p.add(scrollPane(compTable), BorderLayout.CENTER);
        p.add(compareBtn,         BorderLayout.SOUTH);
        return p;
    }

    // ── Status bar ────────────────────────────────────────────────────────────

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 6));
        bar.setBackground(new Color(10, 13, 22));
        bar.setBorder(new MatteBorder(1, 0, 0, 0, new Color(40, 50, 80)));

        statusLabel = new JLabel("Ready — Add processes and click Run.");
        statusLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));
        statusLabel.setForeground(TEXT_DIM);

        JLabel alphaInfo = new JLabel("  |  AI α = 0.5  |  Non-Preemptive");
        alphaInfo.setFont(new Font("Monospaced", Font.PLAIN, 11));
        alphaInfo.setForeground(new Color(70, 90, 120));

        bar.add(statusLabel);
        bar.add(alphaInfo);
        return bar;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Actions
    // ─────────────────────────────────────────────────────────────────────────

    private void addProcessRow() {
        inputModel.addRow(new Object[]{nextPid++, 0, 0});
        setStatus("Process P" + (nextPid - 1) + " added. Edit arrival and burst times.");
    }

    private void runScheduling() {
        if (!collectInputs()) return;

        String algo = (String) algoCombo.getSelectedItem();
        ScheduleResult result;

        switch (algo) {
            case "SJF":          result = scheduler.runSJF(processList);  break;
            case "AI Scheduler": result = scheduler.runAI(processList);   break;
            default:             result = scheduler.runFCFS(processList); break;
        }
        lastResult = result;

        populateResultTable(result);
        ganttPanel.setGanttData(result.getGanttChart());
        ganttAlgoLabel.setText("Gantt Chart — " + result.getAlgorithmName()
                + String.format("   (Avg WT: %.2f  |  Avg TAT: %.2f)",
                result.getAvgWaitingTime(), result.getAvgTurnaroundTime()));

        setStatus(String.format("[%s] Scheduled %d processes. Avg WT=%.2f  Avg TAT=%.2f",
                algo, processList.size(),
                result.getAvgWaitingTime(), result.getAvgTurnaroundTime()));
    }

    private void runComparison() {
        if (!collectInputs()) return;

        ScheduleResult fcfs = scheduler.runFCFS(processList);
        ScheduleResult sjf  = scheduler.runSJF(processList);
        ScheduleResult ai   = scheduler.runAI(processList);

        ScheduleResult[] results = {fcfs, sjf, ai};

        // Find best (lowest avg waiting time)
        double minWT = Double.MAX_VALUE;
        for (ScheduleResult r : results) minWT = Math.min(minWT, r.getAvgWaitingTime());
        final double bestWT = minWT;

        compModel.setRowCount(0);
        for (ScheduleResult r : results) {
            String status = (r.getAvgWaitingTime() == bestWT) ? "★ BEST" : "";
            compModel.addRow(new Object[]{
                r.getAlgorithmName(),
                String.format("%.2f", r.getAvgWaitingTime()),
                String.format("%.2f", r.getAvgTurnaroundTime()),
                status
            });
        }
        setStatus("Comparison complete. Best algorithm highlighted in green.");
    }

    private void resetAll() {
        processList.clear();
        nextPid = 1;
        inputModel.setRowCount(0);
        resultModel.setRowCount(0);
        compModel.setRowCount(0);
        ganttPanel.setGanttData(Collections.emptyList());
        ganttAlgoLabel.setText("Gantt Chart");
        setStatus("Reset. All processes cleared.");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Data Collection & Validation
    // ─────────────────────────────────────────────────────────────────────────

    private boolean collectInputs() {
        // Commit any ongoing cell edit
        if (inputTable.isEditing()) inputTable.getCellEditor().stopCellEditing();

        if (inputModel.getRowCount() == 0) {
            showError("No processes added. Click 'Add Process' first.");
            return false;
        }

        processList.clear();
        for (int r = 0; r < inputModel.getRowCount(); r++) {
            try {
                int pid     = (Integer) inputModel.getValueAt(r, 0);
                Object atObj = inputModel.getValueAt(r, 1);
                Object btObj = inputModel.getValueAt(r, 2);

                if (atObj == null || btObj == null) {
                    showError("Row " + (r + 1) + ": Arrival and Burst times cannot be empty.");
                    return false;
                }
                int at = Integer.parseInt(atObj.toString().trim());
                int bt = Integer.parseInt(btObj.toString().trim());

                if (at < 0) { showError("Row " + (r+1) + ": Arrival time cannot be negative."); return false; }
                if (bt <= 0){ showError("Row " + (r+1) + ": Burst time must be > 0.");          return false; }

                processList.add(new Process(pid, at, bt));
            } catch (NumberFormatException ex) {
                showError("Row " + (r + 1) + ": Please enter valid integers.");
                return false;
            }
        }
        return true;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Result table population
    // ─────────────────────────────────────────────────────────────────────────

    private void populateResultTable(ScheduleResult result) {
        resultModel.setRowCount(0);
        boolean isAI = result.getAlgorithmName().contains("AI");

        for (Process p : result.getProcesses()) {
            String predicted = isAI
                    ? String.format("%.2f", p.getPredictedBurstTime())
                    : "—";
            resultModel.addRow(new Object[]{
                "P" + p.getPid(),
                p.getArrivalTime(),
                p.getBurstTime(),
                predicted,
                p.getStartTime(),
                p.getCompletionTime(),
                p.getTurnaroundTime(),
                p.getWaitingTime()
            });
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // UI Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private JTable styledTable(DefaultTableModel model) {
        JTable table = new JTable(model) {
            @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                if (!isRowSelected(row)) {
                    c.setBackground(row % 2 == 0 ? TABLE_ROW1 : TABLE_ROW2);
                } else {
                    c.setBackground(new Color(50, 80, 130));
                }
                c.setForeground(TEXT_MAIN);
                return c;
            }
        };
        table.setBackground(TABLE_ROW1);
        table.setForeground(TEXT_MAIN);
        table.setGridColor(new Color(35, 45, 70));
        table.setRowHeight(26);
        table.setFont(new Font("Monospaced", Font.PLAIN, 12));
        table.setSelectionBackground(new Color(50, 80, 130));
        table.setSelectionForeground(Color.WHITE);
        table.setShowGrid(true);

        // Header styling
        JTableHeader header = table.getTableHeader();
        header.setBackground(TABLE_HDR);
        header.setForeground(ACCENT);
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, ACCENT));

        return table;
    }

    private JScrollPane scrollPane(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(new Color(40, 50, 80)));
        sp.setBackground(BG_CARD);
        sp.getViewport().setBackground(TABLE_ROW1);
        return sp;
    }

    private JButton makeButton(String text, Color baseColor) {
        JButton btn = new JButton(text);
        btn.setBackground(baseColor);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(7, 16, 7, 16));

        // Hover effect
        Color hover = baseColor.brighter();
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btn.setBackground(hover); }
            @Override public void mouseExited(MouseEvent e)  { btn.setBackground(baseColor); }
        });
        return btn;
    }

    private void styleCombo(JComboBox<String> cb) {
        cb.setBackground(BG_CARD);
        cb.setForeground(TEXT_MAIN);
        cb.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cb.setBorder(BorderFactory.createLineBorder(ACCENT, 1));
    }

    private JLabel sectionLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        lbl.setForeground(ACCENT);
        lbl.setBorder(new EmptyBorder(0, 0, 6, 0));
        return lbl;
    }

    private void setStatus(String msg) {
        statusLabel.setText(msg);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Input Error",
                JOptionPane.ERROR_MESSAGE);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Comparison table renderer (highlights best algorithm)
    // ─────────────────────────────────────────────────────────────────────────

    private class ComparisonRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            Component c = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);

            String status = (String) compModel.getValueAt(row, 3);
            boolean isBest = "★ BEST".equals(status);

            if (!isSelected) {
                if (isBest) {
                    c.setBackground(BEST_ALGO);
                    c.setForeground(ACCENT2);
                } else {
                    c.setBackground(row % 2 == 0 ? TABLE_ROW1 : TABLE_ROW2);
                    c.setForeground(TEXT_MAIN);
                }
            }

            if (column == 3 && isBest) {
                ((JLabel) c).setFont(new Font("SansSerif", Font.BOLD, 12));
                c.setForeground(GOLD);
            }
            return c;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Entry point
    // ─────────────────────────────────────────────────────────────────────────

    public static void main(String[] args) {
        // Use system look-and-feel as a base, then override with custom colours
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}

        // Dark defaults for dialogs etc.
        UIManager.put("OptionPane.background",       BG_PANEL);
        UIManager.put("Panel.background",            BG_PANEL);
        UIManager.put("OptionPane.messageForeground", TEXT_MAIN);

        SwingUtilities.invokeLater(SchedulerGUI::new);
    }
}
