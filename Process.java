/**
 * Process.java
 * Represents a single process in the CPU Scheduler.
 * Stores all timing metrics computed after scheduling.
 */
public class Process {
    private int pid;
    private int arrivalTime;
    private int burstTime;

    // Computed fields (set after scheduling)
    private int completionTime;
    private int waitingTime;
    private int turnaroundTime;
    private int startTime;

    // AI Scheduler: predicted burst time using exponential averaging
    private double predictedBurstTime;

    public Process(int pid, int arrivalTime, int burstTime) {
        this.pid = pid;
        this.arrivalTime = arrivalTime;
        this.burstTime = burstTime;
        this.predictedBurstTime = burstTime; // Initial prediction = actual burst
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public int getPid()             { return pid; }
    public int getArrivalTime()     { return arrivalTime; }
    public int getBurstTime()       { return burstTime; }
    public int getCompletionTime()  { return completionTime; }
    public int getWaitingTime()     { return waitingTime; }
    public int getTurnaroundTime()  { return turnaroundTime; }
    public int getStartTime()       { return startTime; }
    public double getPredictedBurstTime() { return predictedBurstTime; }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void setCompletionTime(int ct)  { this.completionTime = ct; }
    public void setWaitingTime(int wt)     { this.waitingTime = wt; }
    public void setTurnaroundTime(int tat) { this.turnaroundTime = tat; }
    public void setStartTime(int st)       { this.startTime = st; }
    public void setPredictedBurstTime(double pbt) { this.predictedBurstTime = pbt; }

    /**
     * Creates a deep copy of this process (so original data is not mutated
     * during scheduling simulations).
     */
    public Process copy() {
        Process p = new Process(pid, arrivalTime, burstTime);
        p.predictedBurstTime = predictedBurstTime;
        return p;
    }

    @Override
    public String toString() {
        return String.format("P%d [AT=%d, BT=%d]", pid, arrivalTime, burstTime);
    }
}
