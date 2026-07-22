package com.darfarm.prixhanout;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DecimalFormat;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private List<MainActivity.Product> products;
    private List<MainActivity.Product> selectedProducts;
    private OnProductClickListener listener;
    private OnDeleteClickListener deleteListener;
    private boolean isEditMode = false;
    private DecimalFormat df = new DecimalFormat("0.00");

    public interface OnProductClickListener {
        void onProductClick(MainActivity.Product product);
        void onProductLongClick(MainActivity.Product product, int position);
    }

    public interface OnDeleteClickListener {
        void onDeleteClick(int position);
    }

    public ProductAdapter(List<MainActivity.Product> products,
                          List<MainActivity.Product> selectedProducts,
                          OnProductClickListener listener) {
        this.products = products;
        this.selectedProducts = selectedProducts;
        this.listener = listener;
    }

    public void setOnDeleteClickListener(OnDeleteClickListener listener) {
        this.deleteListener = listener;
    }

    public void setEditMode(boolean editMode) {
        this.isEditMode = editMode;
        notifyDataSetChanged();
    }

    public boolean isEditMode() {
        return isEditMode;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        MainActivity.Product product = products.get(position);
        holder.tvName.setText(product.getName());
        holder.tvPrice.setText(df.format(product.getPrice()) + " درهم");

        // Handle product image
        if (product.getImageUri() != null && !product.getImageUri().isEmpty()) {
            holder.imgProduct.setImageURI(Uri.parse(product.getImageUri()));
            holder.imgProduct.setPadding(0, 0, 0, 0); // Remove padding for real image
        } else {
            holder.imgProduct.setImageResource(R.drawable.ic_product_placeholder);
            holder.imgProduct.setPadding(12, 12, 12, 12); // Add padding for placeholder icon
        }

        if (isEditMode) {
            holder.btnDelete.setVisibility(View.VISIBLE);
            holder.tvCount.setVisibility(View.GONE);

            holder.itemView.setOnClickListener(null);
            holder.itemView.setOnLongClickListener(null);

            holder.btnDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (deleteListener != null) {
                        deleteListener.onDeleteClick(position);
                    }
                }
            });
        } else {
            holder.btnDelete.setVisibility(View.GONE);

            int count = 0;
            for (MainActivity.Product p : selectedProducts) {
                if (p.getName().equals(product.getName()) && p.getPrice() == product.getPrice()) {
                    count++;
                }
            }

            if (count > 0) {
                holder.container.setBackgroundResource(R.drawable.bg_selected);
                holder.tvCount.setVisibility(View.VISIBLE);
                holder.tvCount.setText("×" + count);
            } else {
                holder.container.setBackgroundResource(R.drawable.bg_normal);
                holder.tvCount.setVisibility(View.GONE);
            }

            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onProductClick(product);
                    }
                }
            });

            holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    if (listener != null) {
                        listener.onProductLongClick(product, position);
                        return true;
                    }
                    return false;
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    static class ProductViewHolder extends RecyclerView.ViewHolder {
        TextView tvName;
        TextView tvPrice;
        TextView tvCount;
        ImageView imgProduct;
        ImageButton btnDelete;
        ViewGroup container;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvProductName);
            tvPrice = itemView.findViewById(R.id.tvProductPrice);
            tvCount = itemView.findViewById(R.id.tvCount);
            imgProduct = itemView.findViewById(R.id.imgProduct);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            container = itemView.findViewById(R.id.container);
        }
    }
}