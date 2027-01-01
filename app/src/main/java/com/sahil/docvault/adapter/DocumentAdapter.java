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
import com.sahil.docvault.model.DocumentModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.DocumentViewHolder> {

    private final List<DocumentModel> documentList;
    private final OnDocumentClickListener listener;

    public interface OnDocumentClickListener {
        void onDocumentClick(DocumentModel document);
    }

    public DocumentAdapter(List<DocumentModel> documentList, OnDocumentClickListener listener) {
        this.documentList = documentList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DocumentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_document, parent, false);
        return new DocumentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DocumentViewHolder holder, int position) {
        DocumentModel doc = documentList.get(position);
        holder.tvDocName.setText(doc.getDocumentName() != null ? doc.getDocumentName() : "Untitled");

        String category = doc.getCategory() != null ? doc.getCategory() : "Uncategorized";
        holder.tvDocCategory.setText(category);

        String fileSizeFormatted = formatFileSize(doc.getFileSize());
        String dateFormatted = formatDate(doc.getCreatedAt());
        holder.tvDocDetails.setText(dateFormatted.isEmpty() ? fileSizeFormatted : fileSizeFormatted + " • " + dateFormatted);

        bindDocumentIcon(holder, doc.getMimeType());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDocumentClick(doc);
            }
        });
    }

    private void bindDocumentIcon(@NonNull DocumentViewHolder holder, String mimeType) {
        String type = mimeType != null ? mimeType.toLowerCase(Locale.ROOT) : "";
        int iconRes;
        int bgColorRes;
        if (type.contains("pdf")) {
            iconRes = R.drawable.ic_doc_pdf;
            bgColorRes = R.color.vault_destructive_soft;
        } else if (type.contains("image")) {
            iconRes = R.drawable.ic_doc_image;
            bgColorRes = R.color.vault_accent_soft;
        } else if (type.contains("text")) {
            iconRes = R.drawable.ic_doc_text;
            bgColorRes = R.color.vault_primary_soft;
        } else {
            iconRes = R.drawable.ic_doc_file;
            bgColorRes = R.color.vault_primary_soft;
        }
        holder.ivDocIcon.setImageResource(iconRes);
        if (holder.docIconContainer != null) {
            int color = ContextCompat.getColor(holder.itemView.getContext(), bgColorRes);
            ViewCompat.setBackgroundTintList(holder.docIconContainer, ColorStateList.valueOf(color));
        }
    }

    @Override
    public int getItemCount() {
        return documentList != null ? documentList.size() : 0;
    }

    public void updateData(List<DocumentModel> newList) {
        documentList.clear();
        if (newList != null) {
            documentList.addAll(newList);
        }
        notifyDataSetChanged();
    }

    private String formatFileSize(long sizeBytes) {
        if (sizeBytes <= 0) return "0 KB";
        double kb = sizeBytes / 1024.0;
        if (kb < 1024) {
            return String.format(Locale.getDefault(), "%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        return String.format(Locale.getDefault(), "%.1f MB", mb);
    }

    private String formatDate(long timestamp) {
        if (timestamp <= 0) return "";
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    static class DocumentViewHolder extends RecyclerView.ViewHolder {
        FrameLayout docIconContainer;
        ImageView ivDocIcon;
        TextView tvDocName, tvDocDetails, tvDocCategory;

        public DocumentViewHolder(@NonNull View itemView) {
            super(itemView);
            docIconContainer = itemView.findViewById(R.id.docIconContainer);
            ivDocIcon = itemView.findViewById(R.id.ivDocIcon);
            tvDocName = itemView.findViewById(R.id.tvDocName);
            tvDocDetails = itemView.findViewById(R.id.tvDocDetails);
            tvDocCategory = itemView.findViewById(R.id.tvDocCategory);
        }
    }
}
