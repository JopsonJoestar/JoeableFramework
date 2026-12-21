package com.joeableframework.ecwms.modules.rule.engine;

import com.joeableframework.ecwms.modules.rule.domain.dto.result.Allocation;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.Candidate;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleTrial;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.TrialStep;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.WaveGroup;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 每行只计入首个排除原因，原始可用量及排序依据保留在候选明细。 */
public class TrialReport {

    private final List<Candidate> candidates = new ArrayList<>();
    private final List<Allocation> allocations = new ArrayList<>();
    private final List<WaveGroup> waves = new ArrayList<>();
    private final List<RuleRow> snapshots = new ArrayList<>();
    private final List<String> triggers = new ArrayList<>();
    private final BigDecimal requested;

    @Getter
    private BigDecimal remaining;

    public TrialReport(BigDecimal requested) {
        this.requested = requested;
        this.remaining = requested;
    }

    public void snapshot(RuleRow rule) {
        snapshots.add(rule);
    }

    public void schedule(List<String> next) {
        triggers.addAll(next);
    }

    public void reject(String key, String bin, String reason) {
        candidates.add(new Candidate(key, bin, BigDecimal.ZERO, reason, List.of()));
    }

    public void accept(String key, String bin, BigDecimal available, List<String> ranking) {
        candidates.add(new Candidate(key, bin, available, "ELIGIBLE", ranking));
    }

    public void allocate(String key, String bin, BigDecimal quantity, String mode, Rank rank) {
        allocations.add(new Allocation(key, bin, quantity, mode, rank.details()));
        remaining = remaining.subtract(quantity);
    }

    public void group(WaveGroup wave) {
        waves.add(wave);
        remaining = remaining.subtract(BigDecimal.valueOf(wave.getOrders().size()));
    }

    public RuleTrial result() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        int eligible = 0;
        for (var candidate : candidates) {
            if ("ELIGIBLE".equals(candidate.getReason())) {
                eligible++;
            } else {
                counts.merge(candidate.getReason(), 1, Integer::sum);
            }
        }
        var steps = new ArrayList<TrialStep>();
        steps.add(new TrialStep("INITIAL", candidates.size()));
        counts.forEach((reason, count) -> steps.add(new TrialStep(reason, count)));
        steps.add(new TrialStep("ELIGIBLE", eligible));
        RuleTrial trial = new RuleTrial();
        trial.setSteps(steps);
        trial.setCandidates(candidates);
        trial.setAllocations(allocations);
        trial.setWaves(waves);
        trial.setSnapshots(snapshots);
        trial.setTriggers(triggers);
        trial.setRequested(requested);
        trial.setRemaining(remaining);
        trial.setAssigned(requested.subtract(remaining));
        return trial;
    }
}
