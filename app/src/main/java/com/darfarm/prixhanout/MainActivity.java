package com.darfarm.prixhanout;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.view.ViewTreeObserver;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.FrameLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_CAMERA_PERMISSION = 102;
    private RecyclerView recyclerView;
    private ProductAdapter adapter;
    private List<Product> productList;
    private List<Product> selectedProducts;

    private TextView tvTotal;
    private TextView tvChangeDh;
    private TextView tvChangeRial;
    private EditText etClientPaid;
    private Button btnNewSale;
    private Button btnClearSelection;
    private FloatingActionButton fabAddProduct;
    private ImageButton btnEditMode;
    private TextView tvEditModeBanner;
    private LinearLayout bottomPanel;
    private int panelFullHeight;
    private ImageButton btnToggleCalculator;
    private boolean isCalculatorVisible = false;
    private LinearLayout buttonsBar;
    private FrameLayout bottomArea;
    private int buttonsBarHeight;

    private static final String PREFS_NAME = "PrixHanoutPrefs";
    private static final String KEY_PRODUCTS = "products";
    private static final int REQUEST_IMAGE_GALLERY = 100;
    private static final int REQUEST_IMAGE_CAMERA = 101;
    private DecimalFormat df = new DecimalFormat("0.00");

    private ImageView currentDialogImageView;
    private Uri currentImageUri;
    private Uri cameraPhotoUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        loadProducts();
        setupRecyclerView();
        setupListeners();
        updateTotal();

        // Measure and position everything after layout
        bottomArea.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                bottomArea.getViewTreeObserver().removeOnGlobalLayoutListener(this);

                buttonsBarHeight = buttonsBar.getHeight();
                panelFullHeight = bottomPanel.getHeight();

                // Panel sits above buttons bar
                FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) bottomPanel.getLayoutParams();
                params.bottomMargin = buttonsBarHeight;
                bottomPanel.setLayoutParams(params);

                // FAB and calculator sit above buttons bar
                fabAddProduct.setTranslationY(-buttonsBarHeight);
                btnToggleCalculator.setTranslationY(-buttonsBarHeight);

                // Set RecyclerView bottom padding so last items aren't hidden by buttons
                recyclerView.setPadding(
                        recyclerView.getPaddingLeft(),
                        recyclerView.getPaddingTop(),
                        recyclerView.getPaddingRight(),
                        buttonsBarHeight + 8  // extra 8dp gap
                );

                // Start with panel hidden below screen
                bottomPanel.setTranslationY(panelFullHeight + buttonsBarHeight);
            }
        });
    }

    private boolean checkCameraPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            if (checkSelfPermission(android.Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
                return false;
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "يجب السماح بالوصول للكاميرا", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerView);
        tvTotal = findViewById(R.id.tvTotal);
        tvChangeDh = findViewById(R.id.tvChangeDh);
        tvChangeRial = findViewById(R.id.tvChangeRial);
        etClientPaid = findViewById(R.id.etClientPaid);
        btnNewSale = findViewById(R.id.btnNewSale);
        btnClearSelection = findViewById(R.id.btnClearSelection);
        fabAddProduct = findViewById(R.id.fabAddProduct);
        btnEditMode = findViewById(R.id.btnEditMode);
        tvEditModeBanner = findViewById(R.id.tvEditModeBanner);
        bottomPanel = findViewById(R.id.bottomPanel);
        btnToggleCalculator = findViewById(R.id.btnToggleCalculator);
        bottomArea = findViewById(R.id.bottomArea);
        buttonsBar = findViewById(R.id.buttonsBar);
    }

    private void loadProducts() {
        productList = new ArrayList<>();
        selectedProducts = new ArrayList<>();

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = prefs.getString(KEY_PRODUCTS, null);

        if (json != null) {
            try {
                JSONArray array = new JSONArray(json);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.getJSONObject(i);
                    String imageUri = obj.optString("imageUri", null);
                    if ("null".equals(imageUri)) imageUri = null;
                    productList.add(new Product(
                        obj.getString("name"),
                        obj.getDouble("price"),
                        imageUri
                    ));
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        } else {
            productList.add(new Product("طماطم", 8.50, null));
            productList.add(new Product("بصل", 5.00, null));
            productList.add(new Product("زيت", 45.00, null));
            productList.add(new Product("سكر", 12.00, null));
            productList.add(new Product("دقيق", 7.50, null));
            productList.add(new Product("حليب", 9.00, null));
            productList.add(new Product("أرز", 18.00, null));
            productList.add(new Product("شاي", 25.00, null));
            saveProducts();
        }
    }

    private void saveProducts() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        JSONArray array = new JSONArray();
        for (Product p : productList) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("name", p.getName());
                obj.put("price", p.getPrice());
                obj.put("imageUri", p.getImageUri());
                array.put(obj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        editor.putString(KEY_PRODUCTS, array.toString());
        editor.apply();
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductAdapter(productList, selectedProducts, new ProductAdapter.OnProductClickListener() {
            @Override
            public void onProductClick(Product product) {
                selectedProducts.add(product);
                updateTotal();
                adapter.notifyDataSetChanged();
                Toast.makeText(MainActivity.this, product.getName() + " تمت الإضافة", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onProductLongClick(Product product, int position) {
                showEditProductDialog(product, position);
            }
        });

        adapter.setOnDeleteClickListener(position -> showDeleteConfirmation(position));

        recyclerView.setAdapter(adapter);
    }

    private void setupListeners() {
        btnNewSale.setOnClickListener(v -> {
            selectedProducts.clear();
            etClientPaid.setText("");
            updateTotal();
            adapter.notifyDataSetChanged();
            Toast.makeText(this, "فاتورة جديدة", Toast.LENGTH_SHORT).show();
        });

        fabAddProduct.setOnClickListener(v -> showAddProductDialog());

        btnToggleCalculator.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isCalculatorVisible) {
                    hideCalculator();
                } else {
                    showCalculator();
                }
            }
        });

        btnEditMode.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean enteringEditMode = !adapter.isEditMode();
                adapter.setEditMode(enteringEditMode);
                if (enteringEditMode) {
                    // Hide calculator if open
                    if (isCalculatorVisible) hideCalculator();
                    // Hide buttons bar in edit mode
                    buttonsBar.setVisibility(View.GONE);
                    btnToggleCalculator.setVisibility(View.GONE);
                    btnEditMode.setImageResource(R.drawable.ic_done);
                    tvEditModeBanner.setVisibility(View.VISIBLE);
                    // Remove list padding so products go to bottom of screen
                    animateRecyclerViewPadding(0);
                    Toast.makeText(MainActivity.this, "وضع التعديل مفعل", Toast.LENGTH_SHORT).show();
                } else {
                    // Show buttons bar when exiting edit mode
                    buttonsBar.setVisibility(View.VISIBLE);
                    btnToggleCalculator.setVisibility(View.VISIBLE);
                    btnEditMode.setImageResource(R.drawable.ic_settings);
                    tvEditModeBanner.setVisibility(View.GONE);
                    // Restore list padding above buttons bar
                    animateRecyclerViewPadding(buttonsBarHeight + 8);
                }
            }
        });

        btnClearSelection.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!selectedProducts.isEmpty()) {
                    selectedProducts.remove(selectedProducts.size() - 1);
                    updateTotal();
                    adapter.notifyDataSetChanged();
                    Toast.makeText(MainActivity.this, "تم التراجع عن آخر منتج", Toast.LENGTH_SHORT).show();
                } else {
                    etClientPaid.setText("");
                    calculateChange();
                    Toast.makeText(MainActivity.this, "تم مسح المبلغ", Toast.LENGTH_SHORT).show();
                }
            }
        });

        etClientPaid.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { calculateChange(); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void showCalculator() {
        isCalculatorVisible = true;
        bottomPanel.setVisibility(View.VISIBLE);
        bottomPanel.setTranslationY(panelFullHeight + buttonsBarHeight);
        bottomPanel.animate()
                .translationY(0)
                .setDuration(250)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        // Move FAB above panel
        fabAddProduct.animate()
                .translationY(-(buttonsBarHeight + panelFullHeight))
                .setDuration(250)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        // Move calculator button above panel
        btnToggleCalculator.animate()
                .translationY(-(buttonsBarHeight + panelFullHeight))
                .setDuration(250)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        // Animate RecyclerView padding to make room for panel + buttons
        animateRecyclerViewPadding(buttonsBarHeight + panelFullHeight);

        // Scroll list to bottom so last products are visible
        recyclerView.post(new Runnable() {
            @Override
            public void run() {
                if (adapter.getItemCount() > 0) {
                    recyclerView.smoothScrollToPosition(adapter.getItemCount() - 1);
                }
            }
        });
    }

    private void hideCalculator() {
        isCalculatorVisible = false;
        bottomPanel.animate()
                .translationY(panelFullHeight + buttonsBarHeight)
                .setDuration(250)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        bottomPanel.setVisibility(View.INVISIBLE);
                    }
                })
                .start();

        // Move FAB back above buttons bar
        fabAddProduct.animate()
                .translationY(-buttonsBarHeight)
                .setDuration(250)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        // Move calculator button back above buttons bar
        btnToggleCalculator.animate()
                .translationY(-buttonsBarHeight)
                .setDuration(250)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        // Animate RecyclerView padding back to buttons-only height
        animateRecyclerViewPadding(buttonsBarHeight);
    }

    private void animateRecyclerViewPadding(final int targetPadding) {
        final int startPadding = recyclerView.getPaddingBottom();
        final int delta = targetPadding - startPadding;

        android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofInt(0, 1);
        animator.setDuration(250);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(android.animation.ValueAnimator animation) {
                float fraction = animation.getAnimatedFraction();
                int newPadding = startPadding + (int) (delta * fraction);
                recyclerView.setPadding(
                        recyclerView.getPaddingLeft(),
                        recyclerView.getPaddingTop(),
                        recyclerView.getPaddingRight(),
                        newPadding
                );
            }
        });
        animator.start();
    }

    private void updateTotal() {
        double total = 0;
        for (Product p : selectedProducts) {
            total += p.getPrice();
        }
        tvTotal.setText("المجموع: " + df.format(total) + " درهم");
        calculateChange();
    }

    private void calculateChange() {
        double total = 0;
        for (Product p : selectedProducts) {
            total += p.getPrice();
        }

        String paidStr = etClientPaid.getText().toString().trim();
        if (paidStr.isEmpty()) {
            tvChangeDh.setText("الباقي: 0.00 درهم");
            tvChangeRial.setText("0 ريال");
            tvChangeDh.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            return;
        }

        try {
            double paid = Double.parseDouble(paidStr);
            double change = paid - total;

            if (change >= 0) {
                int rial = (int) (change * 20);
                tvChangeDh.setText("الباقي: " + df.format(change) + " درهم");
                tvChangeRial.setText(rial + " ريال");
                tvChangeDh.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            } else {
                tvChangeDh.setText("النقص: " + df.format(Math.abs(change)) + " درهم");
                tvChangeRial.setText("");
                tvChangeDh.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            }
        } catch (NumberFormatException e) {
            tvChangeDh.setText("الباقي: ---");
            tvChangeRial.setText("");
        }
    }

    private void showAddProductDialog() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        // Set window properties BEFORE setting content and showing
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        dialog.setContentView(R.layout.dialog_product);

        // Apply margins to the root view of the dialog
        View rootView = dialog.findViewById(android.R.id.content);
        if (rootView != null) {
            int margin = (int) (16 * getResources().getDisplayMetrics().density);
            ((ViewGroup.MarginLayoutParams) rootView.getLayoutParams()).setMargins(margin, 0, margin, 0);
            rootView.requestLayout();
        }

        final EditText etName = dialog.findViewById(R.id.etProductName);
        final EditText etPrice = dialog.findViewById(R.id.etProductPrice);
        Button btnSave = dialog.findViewById(R.id.btnSave);
        Button btnCancel = dialog.findViewById(R.id.btnCancel);
        Button btnPickImage = dialog.findViewById(R.id.btnPickImage);
        final ImageView imgPreview = dialog.findViewById(R.id.imgPreview);

        // RESET image state for this new dialog
        currentDialogImageView = imgPreview;
        currentImageUri = null;
        imgPreview.setVisibility(View.GONE);

        btnPickImage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showImagePickerOptions();
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = etName.getText().toString().trim();
                String priceStr = etPrice.getText().toString().trim();

                if (name.isEmpty() || priceStr.isEmpty()) {
                    Toast.makeText(MainActivity.this, "يرجى ملء جميع الحقول", Toast.LENGTH_SHORT).show();
                    return;
                }

                try {
                    double price = Double.parseDouble(priceStr);
                    String imageUriStr = currentImageUri != null ? currentImageUri.toString() : null;
                    productList.add(new Product(name, price, imageUriStr));
                    saveProducts();
                    adapter.notifyDataSetChanged();
                    dialog.dismiss();
                    Toast.makeText(MainActivity.this, "تمت إضافة المنتج", Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(MainActivity.this, "سعر غير صالح", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private void showImagePickerOptions() {
        String[] options = {"الكاميرا", "معرض الصور"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("اختيار صورة");
        builder.setItems(options, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (which == 0) {
                    if (checkCameraPermission()) {
                        openCamera();
                    }
                } else {
                    openGallery();
                }
            }
        });
        builder.setNegativeButton("إلغاء", null);
        builder.show();
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQUEST_IMAGE_GALLERY);
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = createImageFile();
            } catch (IOException ex) {
                Toast.makeText(this, "خطأ في إنشاء ملف الصورة", Toast.LENGTH_SHORT).show();
            }
            if (photoFile != null) {
                cameraPhotoUri = FileProvider.getUriForFile(this,
                        getPackageName() + ".fileprovider",
                        photoFile);
                intent.putExtra(MediaStore.EXTRA_OUTPUT, cameraPhotoUri);
                startActivityForResult(intent, REQUEST_IMAGE_CAMERA);
            }
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "PRODUCT_" + timeStamp + "_";
        File storageDir = getExternalFilesDir("Pictures");
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_IMAGE_GALLERY && data != null) {
                currentImageUri = data.getData();
            } else if (requestCode == REQUEST_IMAGE_CAMERA) {
                currentImageUri = cameraPhotoUri;
            }

            if (currentImageUri != null && currentDialogImageView != null) {
                currentDialogImageView.setImageURI(currentImageUri);
                currentDialogImageView.setVisibility(View.VISIBLE);
            }
        }
    }

    private void showEditProductDialog(Product product, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("تعديل / حذف");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 20);

        EditText etName = new EditText(this);
        etName.setText(product.getName());
        etName.setHint("اسم المنتج");
        layout.addView(etName);

        EditText etPrice = new EditText(this);
        etPrice.setText(String.valueOf(product.getPrice()));
        etPrice.setHint("السعر بالدرهم");
        etPrice.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(etPrice);

        builder.setView(layout);

        builder.setPositiveButton("تعديل", (dialog, which) -> {
            String name = etName.getText().toString().trim();
            String priceStr = etPrice.getText().toString().trim();

            if (!name.isEmpty() && !priceStr.isEmpty()) {
                try {
                    double price = Double.parseDouble(priceStr);
                    productList.get(position).setName(name);
                    productList.get(position).setPrice(price);
                    saveProducts();
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "تم تعديل المنتج", Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "سعر غير صالح", Toast.LENGTH_SHORT).show();
                }
            }
        });

        builder.setNegativeButton("حذف", (dialog, which) -> {
            productList.remove(position);
            saveProducts();
            adapter.notifyDataSetChanged();
            Toast.makeText(this, "تم حذف المنتج", Toast.LENGTH_SHORT).show();
        });

        builder.setNeutralButton("إلغاء", null);
        builder.show();
    }

    private void showDeleteConfirmation(int position) {
        Product product = productList.get(position);
        new AlertDialog.Builder(this)
                .setTitle("تأكيد الحذف")
                .setMessage("هل تريد حذف \"" + product.getName() + "\" من قائمة المنتجات؟")
                .setPositiveButton("حذف", (dialog, which) -> {
                    // Remove from current sale if present
                    java.util.Iterator<Product> iterator = selectedProducts.iterator();
                    while (iterator.hasNext()) {
                        Product p = iterator.next();
                        if (p.getName().equals(product.getName()) && p.getPrice() == product.getPrice()) {
                            iterator.remove();
                        }
                    }
                    productList.remove(position);
                    saveProducts();
                    adapter.notifyDataSetChanged();
                    updateTotal();
                    Toast.makeText(this, "تم حذف المنتج", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    public static class Product {
        private String name;
        private double price;
        private String imageUri;

        public Product(String name, double price, String imageUri) {
            this.name = name;
            this.price = price;
            this.imageUri = imageUri;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public double getPrice() { return price; }
        public void setPrice(double price) { this.price = price; }
        public String getImageUri() { return imageUri; }
        public void setImageUri(String imageUri) { this.imageUri = imageUri; }
    }
}
