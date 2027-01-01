package com.sahil.docvault.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.sahil.docvault.R;

import java.util.List;
import java.util.Map;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    private final List<String> categories;
    private final Map<String, Integer> categoryCounts;
    private final OnCategoryClickListener listener;

    public interface OnCategoryClickListener {
        void onCategoryClick(String categoryName);
    }

    public CategoryAdapter(List<String> categories, Map<String, Integer> categoryCounts, OnCategoryClickListener listener) {
        this.categories = categories;
        this.categoryCounts = categoryCounts;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        String category = categories.get(position);
        holder.tvCategoryName.setText(category);
        holder.tvCategorySubtitle.setText(getCategorySubtitle(category));

        int count = categoryCounts != null && categoryCounts.containsKey(category) && categoryCounts.get(category) != null
                ? categoryCounts.get(category) : 0;
        holder.tvCategoryCount.setText(count + (count == 1 ? " doc" : " docs"));

        bindCategoryVisuals(holder, category);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCategoryClick(category);
            }
        });
    }

    private void bindCategoryVisuals(@NonNull CategoryViewHolder holder, String category) {
        int iconRes;
        int bgColorRes;
        switch (category) {
            case "Identity":
                iconRes = R.drawable.ic_cat_identity;
                bgColorRes = R.color.vault_primary_soft;
                break;
            case "Financial":
                iconRes = R.drawable.ic_cat_financial;
                bgColorRes = R.color.vault_accent_soft;
                break;
            case "Medical":
                iconRes = R.drawable.ic_cat_medical;
                bgColorRes = R.color.vault_destructive_soft;
                break;
            case "Legal":
                iconRes = R.drawable.ic_cat_legal;
                bgColorRes = R.color.vault_purple_soft;
                break;
            case "Personal":
                iconRes = R.drawable.ic_cat_personal;
                bgColorRes = R.color.vault_warning_soft;
                break;
            case "Work":
                iconRes = R.drawable.ic_cat_work;
                bgColorRes = R.color.vault_teal_soft;
                break;
            default:
                iconRes = R.drawable.ic_doc_file;
                bgColorRes = R.color.vault_primary_soft;
                break;
        }
        holder.ivCategoryIcon.setImageResource(iconRes);
        if (holder.catIconContainer != null) {
            int color = ContextCompat.getColor(holder.itemView.getContext(), bgColorRes);
            ViewCompat.setBackgroundTintList(holder.catIconContainer, ColorStateList.valueOf(color));
        }
    }

    @Override
    public int getItemCount() {
        return categories != null ? categories.size() : 0;
    }

    private String getCategorySubtitle(String category) {
        switch (category) {
            case "Identity": return "Passports, IDs, Licenses";
            case "Financial": return "Bank statements, Tax, Cards";
            case "Medical": return "Prescriptions, Insurance, Lab reports";
            case "Legal": return "Contracts, Deeds, Agreements";
            case "Personal": return "Notes, Certificates, Resumes";
            case "Work": return "Projects, Invoices, Reports";
            default: return "Saved documents";
        }
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        FrameLayout catIconContainer;
        ImageView ivCategoryIcon;
        TextView tvCategoryName, tvCategorySubtitle, tvCategoryCount;

        public CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            catIconContainer = itemView.findViewById(R.id.catIconContainer);
            ivCategoryIcon = itemView.findViewById(R.id.ivCategoryIcon);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            tvCategorySubtitle = itemView.findViewById(R.id.tvCategorySubtitle);
            tvCategoryCount = itemView.findViewById(R.id.tvCategoryCount);
        }
    }
}
