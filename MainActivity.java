package com.personal.finance;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private DbHelper db;
    private TextView summary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new DbHelper(this);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 40, 40, 40);

        TextView head = new TextView(this);
        head.setText("إدارة أموالي");
        head.setTextSize(24);
        head.setGravity(Gravity.CENTER);
        root.addView(head);

        summary = new TextView(this);
        summary.setTextSize(16);
        summary.setPadding(0, 32, 0, 32);
        root.addView(summary);

        addSectionButton(root, "الحسابات", "accounts");
        addSectionButton(root, "الأملاك", "assets");
        addSectionButton(root, "الديون", "debts");
        addSectionButton(root, "الراتب", "salary");
        addSectionButton(root, "المصاريف", "expenses");

        scroll.addView(root);
        setContentView(scroll);
    }

    private void addSectionButton(LinearLayout root, String text, String section) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> {
            Intent i = new Intent(this, SectionActivity.class);
            i.putExtra("section", section);
            startActivity(i);
        });
        root.addView(b);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateSummary();
    }

    private void updateSummary() {
        String month = SectionActivity.thisMonth();
        String today = SectionActivity.today();

        double accounts = db.sum("SELECT COALESCE(SUM(amount),0) FROM accounts");
        double assets = db.sum("SELECT COALESCE(SUM(amount),0) FROM assets");
        double owedToMe = db.sum("SELECT COALESCE(SUM(amount),0) FROM debts WHERE direction='to_me' AND paid=0");
        double iOwe = db.sum("SELECT COALESCE(SUM(amount),0) FROM debts WHERE direction='i_owe' AND paid=0");
        double netWorth = accounts + assets + owedToMe - iOwe;

        double salary = db.sum("SELECT COALESCE(SUM(amount),0) FROM salary WHERE month=?", month);
        double spent = db.sum("SELECT COALESCE(SUM(amount),0) FROM expenses WHERE substr(date,1,7)=?", month);
        int overdue = (int) db.sum("SELECT COUNT(*) FROM debts WHERE paid=0 AND due<>'' AND due<?", today);

        StringBuilder sb = new StringBuilder();
        sb.append("صافي الثروة: ").append(DbHelper.money(netWorth)).append("\n\n");
        sb.append("الحسابات: ").append(DbHelper.money(accounts)).append("\n");
        sb.append("الأملاك: ").append(DbHelper.money(assets)).append("\n");
        sb.append("لي عند الآخرين: ").append(DbHelper.money(owedToMe)).append("\n");
        sb.append("عليّ للآخرين: ").append(DbHelper.money(iOwe)).append("\n\n");
        sb.append("راتب هذا الشهر: ").append(DbHelper.money(salary)).append("\n");
        sb.append("مصاريف هذا الشهر: ").append(DbHelper.money(spent)).append("\n");
        sb.append("المتبقي: ").append(DbHelper.money(salary - spent));
        if (overdue > 0) {
            sb.append("\n\n⚠ ديون مستحقة وغير مسددة: ").append(overdue);
        }
        summary.setText(sb.toString());
    }
}
