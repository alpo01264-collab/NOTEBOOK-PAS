package ru.notebookpas.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.net.URI;

public class MainActivity extends Activity {
    private WebView webView;
    private String origin;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        showConnection();
    }

    private boolean localAddress(String host) {
        if (host == null || !host.matches("\\d{1,3}(\\.\\d{1,3}){3}")) return false;
        String[] parts = host.split("\\.");
        int[] octets = new int[4];
        for (int i = 0; i < 4; i++) {
            octets[i] = Integer.parseInt(parts[i]);
            if (octets[i] > 255) return false;
        }
        return octets[0] == 10 || (octets[0] == 192 && octets[1] == 168)
                || (octets[0] == 172 && octets[1] >= 16 && octets[1] <= 31)
                || (octets[0] == 169 && octets[1] == 254);
    }

    private void showConnection() {
        if (webView != null) { webView.destroy(); webView = null; }
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 64, 48, 32);
        layout.setBackgroundColor(0xfff6f8f5);
        TextView title = new TextView(this);
        title.setText("Notebook PAS"); title.setTextSize(26); title.setTextColor(0xff205f49);
        layout.addView(title);
        TextView instructions = new TextView(this);
        instructions.setText("Подключитесь к той же сети Wi-Fi, что и ноутбук. Запустите сервер на ноутбуке и введите адрес из окна «Подключить телефон».\n\nИспользуйте только доверенную домашнюю сеть: соединение не защищено HTTPS.");
        instructions.setTextSize(15); instructions.setPadding(0, 28, 0, 24);
        layout.addView(instructions);
        EditText address = new EditText(this);
        address.setSingleLine(true); address.setHint("Например, 192.168.1.10:4173");
        address.setText(getPreferences(MODE_PRIVATE).getString("address", ""));
        layout.addView(address);
        Button connect = new Button(this); connect.setText("Подключиться");
        layout.addView(connect);
        connect.setOnClickListener(v -> {
            String input = address.getText().toString().trim();
            if (!input.startsWith("http://")) input = "http://" + input;
            try {
                URI uri = new URI(input);
                if (!"http".equals(uri.getScheme()) || !localAddress(uri.getHost()) || uri.getUserInfo() != null || (uri.getPort() != -1 && (uri.getPort() < 1 || uri.getPort() > 65535)) || (uri.getPath() != null && !uri.getPath().isEmpty() && !uri.getPath().equals("/")) || uri.getQuery() != null || uri.getFragment() != null) throw new IllegalArgumentException();
                origin = "http://" + uri.getHost() + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
                getPreferences(MODE_PRIVATE).edit().putString("address", origin).apply();
                openWebView();
            } catch (Exception e) { Toast.makeText(this, "Введите локальный IPv4-адрес и порт", Toast.LENGTH_LONG).show(); }
        });
        setContentView(layout);
    }

    private void openWebView() {
        LinearLayout layout = new LinearLayout(this); layout.setOrientation(LinearLayout.VERTICAL);
        Button back = new Button(this); back.setText("← Сменить адрес ноутбука"); back.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        back.setOnClickListener(v -> showConnection()); layout.addView(back);
        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(false);
        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                return !(url.equals(origin) || url.startsWith(origin + "/"));
            }
        });
        layout.addView(webView, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(layout); webView.loadUrl(origin + "/");
    }

    @Override public void onBackPressed() {
        if (webView != null) new AlertDialog.Builder(this).setMessage("Вернуться к подключению?").setPositiveButton("Да", (d, w) -> showConnection()).setNegativeButton("Нет", null).show();
        else super.onBackPressed();
    }
    @Override protected void onDestroy() { if (webView != null) webView.destroy(); super.onDestroy(); }
}
