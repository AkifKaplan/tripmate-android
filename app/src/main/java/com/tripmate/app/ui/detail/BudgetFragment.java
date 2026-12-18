package com.tripmate.app.ui.detail;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tripmate.app.R;
import com.tripmate.app.data.local.entity.Expense;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.databinding.DialogAddExpenseBinding;
import com.tripmate.app.databinding.FragmentBudgetBinding;
import com.tripmate.app.databinding.ItemExpenseBinding;
import com.tripmate.app.viewmodel.TripViewModel;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Bütçe & Harcama Alt Modülü: Tahmini bütçe vs. yapılan harcamalar,
 * kategori bazlı kırılım (Ulaşım, Konaklama, Yemek, Diğer) ve Spinner ile '+ Harcama Ekle'.
 */
public class BudgetFragment extends Fragment {

    private static final String ARG_TRIP_ID = "arg_trip_id";
    private static final Locale TR_LOCALE = new Locale("tr", "TR");
    private static final String[] EXPENSE_CATEGORIES = {"Ulaşım", "Konaklama", "Yemek", "Diğer"};

    private FragmentBudgetBinding binding;
    private TripViewModel tripViewModel;
    private ExpenseAdapter expenseAdapter;

    private long tripId;
    private Trip currentTrip;
    private List<Expense> currentExpenses = new ArrayList<>();

    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(TR_LOCALE);

    public static BudgetFragment newInstance(long tripId) {
        BudgetFragment fragment = new BudgetFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_TRIP_ID, tripId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            tripId = getArguments().getLong(ARG_TRIP_ID, -1L);
        }
        currencyFormat.setMaximumFractionDigits(0);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBudgetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tripViewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        expenseAdapter = new ExpenseAdapter(expense -> tripViewModel.deleteExpense(expense));
        binding.rvExpenses.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvExpenses.setAdapter(expenseAdapter);

        binding.btnAddExpense.setOnClickListener(v -> showAddExpenseDialog());

        observeData();
    }

    private void observeData() {
        tripViewModel.getTripById(tripId).observe(getViewLifecycleOwner(), trip -> {
            currentTrip = trip;
            refreshBudgetSummary();
        });

        tripViewModel.getExpensesByTripId(tripId).observe(getViewLifecycleOwner(), expenses -> {
            currentExpenses = expenses != null ? expenses : new ArrayList<>();
            expenseAdapter.submitList(currentExpenses);
            if (binding != null) {
                binding.tvExpensesEmpty.setVisibility(currentExpenses.isEmpty() ? View.VISIBLE : View.GONE);
            }
            refreshBudgetSummary();
        });
    }

    private void refreshBudgetSummary() {
        if (binding == null) {
            return;
        }
        double estimated = currentTrip != null ? currentTrip.getEstimatedBudget() : 0.0;
        double totalSpent = 0.0;
        double transportSum = 0.0;
        double hotelSum = 0.0;
        double foodSum = 0.0;
        double otherSum = 0.0;

        for (Expense e : currentExpenses) {
            totalSpent += e.getAmount();
            String cat = e.getCategory() != null ? e.getCategory() : "Diğer";
            if ("Ulaşım".equals(cat)) {
                transportSum += e.getAmount();
            } else if ("Konaklama".equals(cat)) {
                hotelSum += e.getAmount();
            } else if ("Yemek".equals(cat)) {
                foodSum += e.getAmount();
            } else {
                otherSum += e.getAmount();
            }
        }

        double remaining = estimated - totalSpent;
        binding.tvEstimatedBudget.setText(currencyFormat.format(estimated) + " TL");
        binding.tvSpentBudget.setText(currencyFormat.format(totalSpent) + " TL");
        binding.tvRemainingBudget.setText(currencyFormat.format(remaining) + " TL");

        int remainingColor = remaining < 0
                ? ContextCompat.getColor(requireContext(), R.color.tm_error)
                : ContextCompat.getColor(requireContext(), R.color.tm_primary);
        binding.tvRemainingBudget.setTextColor(remainingColor);

        int usagePercent = estimated > 0
                ? (int) Math.min(100, Math.round((totalSpent * 100.0) / estimated))
                : (totalSpent > 0 ? 100 : 0);
        binding.progressBudgetUsage.setProgress(usagePercent);

        String breakdown = String.format(
                TR_LOCALE,
                "Ulaşım: %s TL  •  Konaklama: %s TL\nYemek: %s TL  •  Diğer: %s TL",
                currencyFormat.format(transportSum),
                currencyFormat.format(hotelSum),
                currencyFormat.format(foodSum),
                currencyFormat.format(otherSum)
        );
        binding.tvCategoryBreakdown.setText(breakdown);
    }

    private void showAddExpenseDialog() {
        DialogAddExpenseBinding dialogBinding = DialogAddExpenseBinding.inflate(getLayoutInflater());

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                EXPENSE_CATEGORIES
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        dialogBinding.spinnerExpenseCategory.setAdapter(spinnerAdapter);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Harcama Ekle")
                .setView(dialogBinding.getRoot())
                .setNegativeButton("İptal", null)
                .setPositiveButton("Kaydet", (dialog, which) -> {
                    String title = dialogBinding.etExpenseTitle.getText() != null
                            ? dialogBinding.etExpenseTitle.getText().toString().trim()
                            : "";
                    String amountText = dialogBinding.etExpenseAmount.getText() != null
                            ? dialogBinding.etExpenseAmount.getText().toString().trim()
                            : "";
                    String category = dialogBinding.spinnerExpenseCategory.getSelectedItem() != null
                            ? dialogBinding.spinnerExpenseCategory.getSelectedItem().toString()
                            : "Diğer";

                    if (title.isEmpty() || amountText.isEmpty()) {
                        Toast.makeText(requireContext(), "Lütfen açıklama ve tutar girin.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    double amount;
                    try {
                        amount = Double.parseDouble(amountText);
                    } catch (NumberFormatException e) {
                        Toast.makeText(requireContext(), "Geçerli bir tutar girin.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (amount <= 0) {
                        Toast.makeText(requireContext(), "Tutar 0'dan büyük olmalıdır.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    tripViewModel.addExpense(new Expense(tripId, title, category, amount));
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private static class ExpenseAdapter extends ListAdapter<Expense, ExpenseAdapter.ExpenseViewHolder> {

        interface OnDeleteExpenseListener {
            void onDelete(Expense expense);
        }

        private final OnDeleteExpenseListener listener;
        private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(TR_LOCALE);

        ExpenseAdapter(OnDeleteExpenseListener listener) {
            super(DIFF_CALLBACK);
            this.listener = listener;
            currencyFormat.setMaximumFractionDigits(0);
        }

        private static final DiffUtil.ItemCallback<Expense> DIFF_CALLBACK = new DiffUtil.ItemCallback<Expense>() {
            @Override
            public boolean areItemsTheSame(@NonNull Expense oldItem, @NonNull Expense newItem) {
                return oldItem.getId() == newItem.getId();
            }

            @Override
            public boolean areContentsTheSame(@NonNull Expense oldItem, @NonNull Expense newItem) {
                return Objects.equals(oldItem.getTitle(), newItem.getTitle())
                        && Objects.equals(oldItem.getCategory(), newItem.getCategory())
                        && Double.compare(oldItem.getAmount(), newItem.getAmount()) == 0;
            }
        };

        @NonNull
        @Override
        public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemExpenseBinding itemBinding = ItemExpenseBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false
            );
            return new ExpenseViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
            holder.bind(getItem(position));
        }

        class ExpenseViewHolder extends RecyclerView.ViewHolder {
            private final ItemExpenseBinding itemBinding;

            ExpenseViewHolder(ItemExpenseBinding itemBinding) {
                super(itemBinding.getRoot());
                this.itemBinding = itemBinding;
            }

            void bind(Expense expense) {
                itemBinding.tvExpenseTitle.setText(expense.getTitle());
                itemBinding.tvExpenseCategory.setText(expense.getCategory());
                itemBinding.tvExpenseAmount.setText(currencyFormat.format(expense.getAmount()) + " TL");

                itemBinding.btnDeleteExpense.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onDelete(expense);
                    }
                });
            }
        }
    }
}
