package com.kaiburr.taskbackend.model;

import lombok.Data;

import java.time.Instant;

@Data
public class TaskExecution {
    private Instant startTime;
    private Instant endTime;
    private String output;

    public Instant getStartTime() {
        return startTime;
    }

    public void setStartTime(Instant startTime) {
        this.startTime = startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public void setEndTime(Instant endTime) {
        this.endTime = endTime;
    }

    public String getOutput() {
        return output;
    }

    public void setOutput(String output) {
        this.output = output;
    }
}