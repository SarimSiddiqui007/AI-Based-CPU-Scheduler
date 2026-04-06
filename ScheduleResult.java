import java.util.List;

/**
 * ScheduleResult.java
 * Aggregates the output of a single scheduling algorithm run:
 *   - ordered list of scheduled processes (with computed metrics)
 *   - Gantt chart entries
 *   - average waiting time / turnaround time
 */
public class ScheduleResult {
    private List<Process> processes;
    private List<GanttEntry> ganttChart;
    private double avgWaitingTime;
    private double avgTurnaroundTime;
    private String algorithmName;

    public ScheduleResult(String algorithmName,
                          List<Process> processes,
                          List<GanttEntry> ganttChart) {
        this.algorithmName = algorithmName;
        this.processes     = processes;
        this.ganttChart    = ganttChart;
        computeAverages();
    }

    private void computeAverages() {
        if (processes == null || processes.isEmpty()) {
            avgWaitingTime    = 0;
            avgTurnaroundTime = 0;
            return;
        }
        double totalWT = 0, totalTAT = 0;
        for (Process p : processes) {
            totalWT  += p.getWaitingTime();
            totalTAT += p.getTurnaroundTime();
        }
        avgWaitingTime    = totalWT  / processes.size();
        avgTurnaroundTime = totalTAT / processes.size();
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public String getAlgorithmName()       { return algorithmName; }
    public List<Process> getProcesses()    { return processes; }
    public List<GanttEntry> getGanttChart(){ return ganttChart; }
    public double getAvgWaitingTime()      { return avgWaitingTime; }
    public double getAvgTurnaroundTime()   { return avgTurnaroundTime; }
}
