package com.personal.finance;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SectionActivity extends AppCompatActivity {

    static final int TEXT = 0, NUM = 1, DATE = 2, CHOICE = 3;

    static class Field {
        final String label, column;
        final int kind;
        final String[] labels, values;

        Field(String label, String column, int kind, String[] labels, String[] values) {
            this.label = label;
            this.column = column;
            this.kind = kind;
            this.labels = labels;
            this.values = values;
        }
    }

    private String section, table, title, orderBy, sumSql, sumLabel;
    private Field[] fields;
    private DbHelper db;
    private TextView totalView;
    private ArrayAdapter<String> adapter;
    private final List<String> items = new ArrayList<>();
    private final List<Long> ids = new ArrayList<>();

    static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(new Date());
    }

    static String thisMonth() {
        return new SimpleDateFormat("yyyy-MM", Locale.ENGLISH).format(new Date());
    }

    private void configure(String s) {
        section = s;
        switch (s) {
            case "accounts":
                title = "الحسابات";
                table = "accounts";
                orderBy = "id";
                sumSql = "SELECT COALESCE(SUM(amount),0) FROM accounts";
                sumLabel = "إجمالي الأرصدة";
                fields = new Field[]{
                        new Field("اسم الحساب", "name", TEXT, null, null),
                        new Field("النوع", "type", CHOICE,
                                new String[]{"نقد", "بنك", "محفظة إلكترونية", "أخرى"},
                                new String[]{"نقد", "بنك", "محفظة", "أخرى"}),
                        new Field("الرصيد", "amount", NUM, null, null),
                        new Field("ملاحظة", "note", TEXT, null, null)
                };
                break;

            case "assets":
                title = "الأملاك";
                table = "assets";
                orderBy = "id";
                sumSql = "SELECT COALESCE(SUM(amount),0) FROM assets";
                sumLabel = "إجمالي القيمة التقديرية";
                fields = new Field[]{
                        new Field("اسم الأصل", "name", TEXT, null, null),
                        new Field("النوع", "type", CHOICE,
                                new String[]{"عقار", "سيارة", "ذهب", "أخرى"},
                                new String[]{"عقار", "سيارة", "ذهب", "أخرى"}),
                        new Field("القيمة التقديرية", "amount", NUM, null, null),
                        new Field("ملاحظة", "note", TEXT, null, null)
                };
                break;

            case "debts":
                title = "الديون";
                table = "debts";
                orderBy = "paid, due";
                sumSql = "SELECT COALESCE(SUM(amount),0) FROM debts WHERE paid=0";
                sumLabel = "إجمالي الديون غير المسددة";
                fields = new Field[]{
                        new Field("الشخص أو الجهة", "name", TEXT, null, null),
                        new Field("الاتجاه", "direction", CHOICE,
                                new String[]{"لي عند الآخرين", "عليّ للآخرين"},
                                new String[]{"to_me", "i_owe"}),
                        new Field("المبلغ", "amount", NUM, null, null),
                        new Field("تاريخ الاستحقاق", "due", DATE, null, null),
                        new Field("ملاحظة", "note", TEXT, null, null)
                };
                break;

            case "expenses":
                title = "المصاريف";
                table = "expenses";
                orderBy = "date DESC, id DESC";
                sumSql = "SELECT COALESCE(SUM(amount),0) FROM expenses WHERE substr(date,1,7)='" + thisMonth() + "'";
                sumLabel = "مصاريف هذا الشهر";
                String[] cats = {"طعام", "مواصلات", "فواتير", "سكن", "تسوق", "صحة", "ترفيه", "أخرى"};
                fields = new Field[]{
                        new Field("التصنيف", "category", CHOICE, cats, cats),
                        new Field("المبلغ", "amount", NUM, null, null),
                        new Field("التاريخ", "date", DATE, null, null),
                        new Field("ملاحظة", "note", TEXT, null, null)
                };
                break;

            case "salary":
                title = "الراتب";
                table = "salary";
                orderBy = "month DESC";
                sumSql = "SELECT COALESCE(SUM(amount),0) FROM salary";
                sumLabel = "إجمالي الرواتب المسجلة";
                fields = new Field[]{
                        new Field("الشهر (YYYY-MM)", "month", TEXT, null, null),
                        new Field("المبلغ", "amount", NUM, null, null),
                        new Field("ملاحظة", "note", TEXT, null, null)
                };
                break;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new DbHelper(this);
        configure(getIntent().getStringExtra("section"));
        setTitle(title);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        totalView = new TextView(this);
        totalView.setTextSize(18);
        totalView.setGravity(Gravity.CENTER);
        totalView.setPadding(0, 0, 0, 24);
        root.addView(totalView);

        Button addBtn = new Button(this);
        addBtn.setText("+ إضافة");
        addBtn.setOnClickListener(v -> showForm());
        root.addView(addBtn);

        ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, items);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, pos, id) -> onRowClick(pos));
        list.setOnItemLongClickListener((parent, view, pos, id) -> {
            confirmDelete(pos);
            return true;
        });
        root.addView(list, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        items.clear();
        ids.clear();
        Cursor c = db.query(table, orderBy);
        while (c.moveToNext()) {
            ids.add(c.getLong(c.getColumnIndexOrThrow("id")));
            items.add(rowText(c));
        }
        c.close();
        adapter.notifyDataSetChanged();
        totalView.setText(sumLabel + ": " + DbHelper.money(db.sum(sumSql)));
    }

    private String rowText(Cursor c) {
        switch (section) {
            case "debts":
                String dir = str(c, "direction").equals("to_me") ? "لي عند " : "عليّ لـ ";
                String s = dir + str(c, "name") + " : " + DbHelper.money(dbl(c, "amount"));
                if (!str(c, "due").isEmpty()) s += " | استحقاق " + str(c, "due");
                if (c.getInt(c.getColumnIndexOrThrow("paid")) == 1) s += "  ✔ مسدد";
                return s;
            case "expenses":
                String note = str(c, "note");
                return str(c, "category") + " : " + DbHelper.money(dbl(c, "amount"))
                        + " | " + str(c, "date") + (note.isEmpty() ? "" : " | " + note);
            case "salary":
                return "راتب " + str(c, "month") + " : " + DbHelper.money(dbl(c, "amount"));
            default:
                return str(c, "name") + " (" + str(c, "type") + ") : " + DbHelper.money(dbl(c, "amount"));
        }
    }

    private String str(Cursor c, String col) {
        String v = c.getString(c.getColumnIndexOrThrow(col));
        return v == null ? "" : v;
    }

    private double dbl(Cursor c, String col) {
        return c.getDouble(c.getColumnIndexOrThrow(col));
    }

    private void onRowClick(int pos) {
        if (section.equals("debts")) {
            // تبديل حالة السداد عند النقر على الدين
            db.exec("UPDATE debts SET paid = 1 - paid WHERE id = ?", new Object[]{ids.get(pos)});
            refresh();
        }
    }

    private void confirmDelete(int pos) {
        new AlertDialog.Builder(this)
                .setMessage("هل تريد حذف هذا السجل؟")
                .setPositiveButton("حذف", (d, w) -> {
                    db.delete(table, ids.get(pos));
                    refresh();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private String defaultFor(Field f) {
        switch (f.column) {
            case "date": return today();
            case "month": return thisMonth();
            default: return "";
        }
    }

    private void showForm() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(48, 24, 48, 8);

        View[] inputs = new View[fields.length];
        for (int i = 0; i < fields.length; i++) {
            Field f = fields[i];
            TextView lbl = new TextView(this);
            lbl.setText(f.label);
            form.addView(lbl);

            if (f.kind == CHOICE) {
                Spinner sp = new Spinner(this);
                sp.setAdapter(new ArrayAdapter<>(this,
                        android.R.layout.simple_spinner_dropdown_item, f.labels));
                inputs[i] = sp;
                form.addView(sp);
            } else {
                EditText et = new EditText(this);
                if (f.kind == NUM) {
                    et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                }
                if (f.kind == DATE) et.setHint("yyyy-MM-dd");
                et.setText(defaultFor(f));
                inputs[i] = et;
                form.addView(et);
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("إضافة " + title)
                .setView(form)
                .setPositiveButton("حفظ", null)
                .setNegativeButton("إلغاء", null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            ContentValues cv = new ContentValues();
            for (int i = 0; i < fields.length; i++) {
                Field f = fields[i];
                if (f.kind == CHOICE) {
                    int idx = ((Spinner) inputs[i]).getSelectedItemPosition();
                    cv.put(f.column, f.values[idx]);
                    continue;
                }
                String txt = ((EditText) inputs[i]).getText().toString().trim();
                if (f.kind == NUM) {
                    if (txt.isEmpty()) txt = "0";
                    try {
                        cv.put(f.column, Double.parseDouble(txt));
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "أدخل رقماً صحيحاً في: " + f.label, Toast.LENGTH_SHORT).show();
                        return;
                    }
                } else {
                    if (f.kind == DATE && !txt.isEmpty() && !txt.matches("\\d{4}-\\d{2}-\\d{2}")) {
                        Toast.makeText(this, "التاريخ يكون بصيغة yyyy-MM-dd", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    cv.put(f.column, txt);
                }
            }
            if (section.equals("debts")) cv.put("paid", 0);
            db.insert(table, cv);
            dialog.dismiss();
            refresh();
        });
    }
}
