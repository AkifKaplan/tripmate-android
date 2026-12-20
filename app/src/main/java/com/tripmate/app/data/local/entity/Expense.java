package com.tripmate.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "expenses",
        foreignKeys = @ForeignKey(
                entity = Trip.class,
                parentColumns = "id",
                childColumns = "tripId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = @Index("tripId")
)
public class Expense {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private long tripId;
    private String title;
    private String category;
    private double amount;

    // v3: Grup harcama bölüşümü için ödeyen kişi adı
    private String paidBy = "Ben";

    public Expense() {
    }

    @Ignore
    public Expense(long tripId, String title, String category, double amount) {
        this(tripId, title, category, amount, "Ben");
    }

    @Ignore
    public Expense(long tripId, String title, String category, double amount, String paidBy) {
        this.tripId = tripId;
        this.title = title;
        this.category = category;
        this.amount = amount;
        this.paidBy = (paidBy != null && !paidBy.trim().isEmpty()) ? paidBy.trim() : "Ben";
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getTripId() {
        return tripId;
    }

    public void setTripId(long tripId) {
        this.tripId = tripId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getPaidBy() {
        return (paidBy != null && !paidBy.trim().isEmpty()) ? paidBy.trim() : "Ben";
    }

    public void setPaidBy(String paidBy) {
        this.paidBy = (paidBy != null && !paidBy.trim().isEmpty()) ? paidBy.trim() : "Ben";
    }
}
