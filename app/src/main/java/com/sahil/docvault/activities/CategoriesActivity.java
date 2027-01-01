package com.sahil.docvault.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.sahil.docvault.R;
import com.sahil.docvault.adapter.CategoryAdapter;
import com.sahil.docvault.database.DatabaseHelper;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class CategoriesActivity extends AppCompatActivity {

    private ImageView btnBackCategories;
    private RecyclerView rvCategories;
    private DatabaseHelper databaseHelper;
    private CategoryAdapter categoryAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categories);

        databaseHelper = new DatabaseHelper(this);
        btnBackCategories = findViewById(R.id.btnBackCategories);
        rvCategories = findViewById(R.id.rvCategories);

        if (btnBackCategories != null) {
            btnBackCategories.setOnClickListener(v -> finish());
        }

        setupCategoriesList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        setupCategoriesList();
    }

    private void setupCategoriesList() {
        if (rvCategories != null) {
            rvCategories.setLayoutManager(new LinearLayoutManager(this));
            List<String> categories = Arrays.asList("Identity", "Financial", "Medical", "Legal", "Personal", "Work");
            Map<String, Integer> categoryCounts = databaseHelper.getCategoryCounts();

            categoryAdapter = new CategoryAdapter(categories, categoryCounts, categoryName -> {
                Intent intent = new Intent(CategoriesActivity.this, DocumentListActivity.class);
                intent.putExtra(DocumentListActivity.EXTRA_CATEGORY, categoryName);
                startActivity(intent);
            });
            rvCategories.setAdapter(categoryAdapter);
        }
    }
}
