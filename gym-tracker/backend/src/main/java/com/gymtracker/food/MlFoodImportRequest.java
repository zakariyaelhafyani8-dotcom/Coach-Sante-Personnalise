package com.gymtracker.food;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public class MlFoodImportRequest {

    private boolean dryRun = true;

    @Min(0)
    private int page = 0;

    @Min(1)
    @Max(200)
    private int size = 100;

    public boolean isDryRun() { return dryRun; }
    public void setDryRun(boolean dryRun) { this.dryRun = dryRun; }
    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }
    public int getSize() { return size; }
    public void setSize(int size) { this.size = size; }
}
