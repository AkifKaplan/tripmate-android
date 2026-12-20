package com.tripmate.app.utils;

import com.tripmate.app.data.local.entity.Expense;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Grup seyahatlerinde harcamaları kişi sayısına / katılımcılara göre bölüştürür ve
 * en az transfer sayısıyla "kim kime ne kadar ödeyecek?" hesaplaşmasını üretir.
 */
public final class ExpenseSplitHelper {

    private ExpenseSplitHelper() {
    }

    public static class SettlementTransfer {
        public final String fromPerson;
        public final String toPerson;
        public final double amount;

        public SettlementTransfer(String fromPerson, String toPerson, double amount) {
            this.fromPerson = fromPerson;
            this.toPerson = toPerson;
            this.amount = amount;
        }
    }

    public static class SplitSummary {
        public final List<String> participants;
        public final double totalSpent;
        public final double perPersonShare;
        public final Map<String, Double> paidByPerson;
        public final List<SettlementTransfer> transfers;

        public SplitSummary(List<String> participants,
                            double totalSpent,
                            double perPersonShare,
                            Map<String, Double> paidByPerson,
                            List<SettlementTransfer> transfers) {
            this.participants = participants;
            this.totalSpent = totalSpent;
            this.perPersonShare = perPersonShare;
            this.paidByPerson = paidByPerson;
            this.transfers = transfers;
        }
    }

    public static List<String> resolveParticipants(String participantsCsv,
                                                   int travelerCount,
                                                   List<Expense> expenses) {
        Set<String> unique = new LinkedHashSet<>();

        if (participantsCsv != null && !participantsCsv.trim().isEmpty()) {
            String[] tokens = participantsCsv.split(",");
            for (String token : tokens) {
                String clean = token.trim();
                if (!clean.isEmpty()) {
                    unique.add(clean);
                }
            }
        }

        if (expenses != null) {
            for (Expense e : expenses) {
                String payer = e.getPaidBy();
                if (!payer.isEmpty()) {
                    unique.add(payer);
                }
            }
        }

        if (unique.isEmpty()) {
            unique.add("Ben");
        }

        int targetCount = Math.max(1, travelerCount);
        int idx = 2;
        while (unique.size() < targetCount) {
            String candidate = "Kişi " + idx;
            unique.add(candidate);
            idx++;
        }

        return new ArrayList<>(unique);
    }

    public static SplitSummary calculateSplit(List<Expense> expenses,
                                              String participantsCsv,
                                              int travelerCount) {
        List<String> participants = resolveParticipants(participantsCsv, travelerCount, expenses);
        Map<String, Double> paidMap = new LinkedHashMap<>();
        for (String p : participants) {
            paidMap.put(p, 0.0);
        }

        double total = 0.0;
        if (expenses != null) {
            for (Expense e : expenses) {
                if (e.getAmount() <= 0) {
                    continue;
                }
                String payer = e.getPaidBy();
                Double existing = paidMap.get(payer);
                paidMap.put(payer, (existing != null ? existing : 0.0) + e.getAmount());
                total += e.getAmount();
            }
        }

        int count = Math.max(1, participants.size());
        double share = total / count;

        List<BalanceEntry> debtors = new ArrayList<>();
        List<BalanceEntry> creditors = new ArrayList<>();

        for (Map.Entry<String, Double> entry : paidMap.entrySet()) {
            double net = entry.getValue() - share;
            if (net < -0.5) {
                debtors.add(new BalanceEntry(entry.getKey(), -net));
            } else if (net > 0.5) {
                creditors.add(new BalanceEntry(entry.getKey(), net));
            }
        }

        debtors.sort(Comparator.comparingDouble((BalanceEntry b) -> b.amount).reversed());
        creditors.sort(Comparator.comparingDouble((BalanceEntry b) -> b.amount).reversed());

        List<SettlementTransfer> transfers = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < debtors.size() && j < creditors.size()) {
            BalanceEntry debtor = debtors.get(i);
            BalanceEntry creditor = creditors.get(j);
            double settle = Math.min(debtor.amount, creditor.amount);
            if (settle >= 1.0) {
                transfers.add(new SettlementTransfer(debtor.name, creditor.name, Math.round(settle)));
            }
            debtor.amount -= settle;
            creditor.amount -= settle;
            if (debtor.amount < 0.5) {
                i++;
            }
            if (creditor.amount < 0.5) {
                j++;
            }
        }

        return new SplitSummary(participants, total, share, paidMap, transfers);
    }

    private static class BalanceEntry {
        final String name;
        double amount;

        BalanceEntry(String name, double amount) {
            this.name = name;
            this.amount = amount;
        }
    }
}
