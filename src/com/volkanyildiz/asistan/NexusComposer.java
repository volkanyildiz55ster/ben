package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Mesaj alanı: üstte yazı, altta ekler, model ve gönderme. Çevresindeki ışık halkası odaklanınca güçlenir. */
final class NexusComposer extends FxCommandRing {
    static final int SEND = 0, CANCEL = 1, SILENCE = 2;

    interface Actions {
        void send(String text);
        void cancel();
        void silence();
    }

    final EditText input;
    final MicButton mic;
    final TextView model;
    final LinearLayout tools;
    private final View send;
    private final Actions actions;
    private int mode = SEND;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final NexusIcon[] marks = {new NexusIcon("send", 0xFFFFFFFF, 20), new NexusIcon("close", 0xFFFFFFFF, 20), new NexusIcon("stop", 0xFFFFFFFF, 20)};

    NexusComposer(final Context c, final Actions actions) {
        super(c);
        this.actions = actions;
        setOrientation(VERTICAL);
        setPadding(Nexus.dp(10), Nexus.dp(8), Nexus.dp(10), Nexus.dp(8));

        LinearLayout upper = new LinearLayout(c);
        ImageView spark = new ImageView(c);
        spark.setImageDrawable(new NexusIcon("spark", 0xFF9FB2FF, 22));
        spark.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        upper.addView(spark, Nexus.at(22, 22, 0, 10, 13, 8, 0));
        input = new EditText(c);
        input.setHint("Mesajınızı yazın…");
        input.setTextColor(Nexus.TEXT);
        input.setHintTextColor(Nexus.dim());
        input.setTextSize(16);
        input.setTypeface(Nexus.font(c, 0));
        input.setBackground(null);
        input.setPadding(0, Nexus.dp(12), Nexus.dp(8), Nexus.dp(8));
        input.setMinHeight(Nexus.dp(46));
        // Tek satır türünde ama görsel olarak çok satırlı: Enter gönderir, uzun metin alta kayar
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT);
        input.setHorizontallyScrolling(false);
        input.setMaxLines(5);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int id, KeyEvent e) {
                if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;
                if (mode != CANCEL) submit();
                return true;
            }
        });
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int n) { }
            public void onTextChanged(CharSequence s, int a, int b, int n) { }
            public void afterTextChanged(Editable s) { refresh(); }
        });
        input.setOnFocusChangeListener(new OnFocusChangeListener() {
            public void onFocusChange(View v, boolean on) { focus(on); }
        });
        upper.addView(input, Nexus.at(0, -2, 1, 0, 0, 0, 0));
        addView(upper, Nexus.at(-1, -2, 0, 0, 0, 0, 0));

        LinearLayout lower = Nexus.open(Nexus.row(c));
        tools = Nexus.open(Nexus.row(c));
        lower.addView(tools, Nexus.at(-2, 46, 0, 0, 0, 0, 0));
        lower.addView(new View(c), Nexus.at(0, 1, 1, 0, 0, 0, 0));
        model = Nexus.text(c, "", 13, 0xFFD5DCFF, 1);
        model.setGravity(Gravity.CENTER_VERTICAL);
        model.setSingleLine(true);
        model.setPadding(Nexus.dp(14), 0, Nexus.dp(10), 0);
        model.setCompoundDrawablesWithIntrinsicBounds(null, null, new NexusIcon("down", 0xFFB6C2F2, 18), null);
        model.setCompoundDrawablePadding(Nexus.dp(4));
        model.setBackground(new NexusGlass(20, NexusGlass.BUTTON));
        lower.addView(model, Nexus.at(-2, 40, 0, 0, 0, 8, 0));
        mic = new MicButton(c, false);
        lower.addView(mic, Nexus.at(48, 48, 0, 0, 0, 4, 0));
        send = new View(c) {
            private Shader ink;
            @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
                ink = new LinearGradient(0, h, w, 0, 0xFF000000 | FxDraw.TEAL, 0xFF000000 | FxDraw.VIOLET, Shader.TileMode.CLAMP);
            }
            @Override protected void drawableStateChanged() { super.drawableStateChanged(); invalidate(); }
            @Override protected void onDraw(Canvas c) {
                float x = getWidth() / 2f, r = x * (isPressed() ? .8f : .86f);
                boolean on = isEnabled();
                p.setColor(0xFFFFFFFF);
                p.setStyle(Paint.Style.FILL);
                p.setShader(ink);
                if (on && FxLevel.softGlow()) { p.setAlpha(isHovered() ? 110 : 60); c.drawCircle(x, x, x, p); }
                p.setAlpha(on ? 255 : 90);
                c.drawCircle(x, x, r, p);
                if (mode == CANCEL && !Access.still) { // düşünürken dönen ince halka
                    p.setShader(null);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(Nexus.dp(2));
                    p.setColor(0xFFFFFFFF);
                    c.drawArc(Nexus.dp(4), Nexus.dp(4), getWidth() - Nexus.dp(4), getHeight() - Nexus.dp(4), FxState.t * 260 % 360, 80, false, p);
                    postInvalidateOnAnimation();
                }
                p.setShader(null);
                int s = (int) (x * .44f);
                marks[mode].tint(on ? 0xFFFFFFFF : 0x99FFFFFF);
                marks[mode].setBounds((int) x - s, (int) x - s, (int) x + s, (int) x + s);
                marks[mode].draw(c);
            }
        };
        send.setClickable(true);
        send.setFocusable(true);
        FxLiquid.attach(send);
        send.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                FxTouch.tick(v);
                if (mode == CANCEL) actions.cancel();
                else if (mode == SILENCE && input.length() == 0) actions.silence();
                else submit();
            }
        });
        lower.addView(send, Nexus.at(48, 48, 0, 0, 0, 0, 0));
        addView(lower, Nexus.at(-1, 50, 0, 0, 2, 0, 0));
        refresh();
    }

    void tool(String icon, String label, OnClickListener l) { tools.addView(Nexus.button(getContext(), icon, label, l), Nexus.at(44, 44, 0, 0, 0, 5, 0)); }

    private void submit() {
        String s = input.getText().toString().trim();
        if (s.isEmpty()) return;
        actions.send(s);
    }

    /** Düğme duruma göre gönderir, bekleyen yanıtı iptal eder ya da konuşmayı susturur. */
    void state(int state) {
        mode = state == FxState.THINKING ? CANCEL : state == FxState.SPEAKING ? SILENCE : SEND;
        refresh();
    }

    private void refresh() {
        if (send == null) return;
        boolean silent = mode == SILENCE && input.length() == 0;
        if (mode == SILENCE && !silent) mode = SEND;
        send.setEnabled(mode != SEND || input.getText().toString().trim().length() > 0);
        send.setContentDescription(mode == CANCEL ? "Yanıtı iptal et" : silent ? "Konuşmayı durdur" : "Gönder");
        send.invalidate();
    }
}
