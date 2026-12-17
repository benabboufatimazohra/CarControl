package com.example.carcontrol;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

/**
 * Joystick rond : on pose le doigt et on fait glisser la bille.
 * Donne x (gauche -1 → droite 1) et y (reculer -1 → avancer 1).
 * La bille revient au centre quand on lâche.
 */
public class JoystickView extends View {

    public interface OnMoveListener {
        void onMove(float x, float y);
    }

    private final Paint fond = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint anneau = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint repere = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bille = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texte = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** Sert à déplacer les dégradés de la bille et du halo sans en recréer. */
    private final Matrix position = new Matrix();

    private final int cFondCentre, cFondBord, cCreme, cSable, cBronze;
    private final String haut, bas, gauche, droite;

    private float cx, cy, rayon, rayonBille;
    private float billeX, billeY;
    private boolean auBord;
    @Nullable
    private OnMoveListener listener;

    public JoystickView(Context context) {
        this(context, null);
    }

    public JoystickView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        cFondCentre = ContextCompat.getColor(context, R.color.joystick_fond);
        cFondBord = ContextCompat.getColor(context, R.color.fond_ecran);
        cCreme = ContextCompat.getColor(context, R.color.texte_principal);
        cSable = ContextCompat.getColor(context, R.color.accent);
        cBronze = ContextCompat.getColor(context, R.color.accent_fonce);

        anneau.setStyle(Paint.Style.STROKE);
        anneau.setStrokeWidth(dp(2));
        anneau.setStrokeCap(Paint.Cap.ROUND);
        anneau.setColor(ContextCompat.getColor(context, R.color.joystick_anneau));
        repere.setStyle(Paint.Style.STROKE);
        repere.setStrokeWidth(dp(1));
        repere.setColor(ContextCompat.getColor(context, R.color.carte_bord));
        texte.setColor(ContextCompat.getColor(context, R.color.texte_secondaire));
        texte.setLetterSpacing(0.1f);

        haut = context.getString(R.string.joy_avancer);
        bas = context.getString(R.string.joy_reculer);
        gauche = context.getString(R.string.joy_gauche);
        droite = context.getString(R.string.joy_droite);
        setContentDescription(context.getString(R.string.joy_description));
        setHapticFeedbackEnabled(true);
    }

    public void setOnMoveListener(@Nullable OnMoveListener l) {
        listener = l;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        // Toujours carré : le plus grand carré qui tient dans la place donnée
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        int taille;
        if (MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED) taille = h;
        else if (MeasureSpec.getMode(heightSpec) == MeasureSpec.UNSPECIFIED) taille = w;
        else taille = Math.min(w, h);
        if (taille == 0) taille = (int) dp(200);
        setMeasuredDimension(taille, taille);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        cx = w / 2f;
        cy = h / 2f;
        rayon = Math.max(1f, Math.min(w, h) / 2f - anneau.getStrokeWidth());
        rayonBille = rayon * 0.30f;
        texte.setTextSize(Math.max(sp(10), Math.min(sp(13), rayon * 0.1f)));

        // Socle : bleu nuit au centre, qui se fond dans le noir vers le bord
        fond.setShader(new RadialGradient(cx, cy, rayon,
                new int[]{cFondCentre, cFondCentre, cFondBord}, new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP));
        // Bille : reflet crème en haut à gauche → sable → bronze (dégradé centré sur 0,0)
        bille.setShader(new RadialGradient(-rayonBille * 0.35f, -rayonBille * 0.35f, rayonBille * 1.4f,
                new int[]{cCreme, cSable, cBronze}, new float[]{0f, 0.45f, 1f},
                Shader.TileMode.CLAMP));
        // Halo sable autour de la bille
        halo.setShader(new RadialGradient(0f, 0f, rayonBille * 1.7f,
                new int[]{avecAlpha(cSable, 80), avecAlpha(cSable, 0)}, null,
                Shader.TileMode.CLAMP));
        centrer();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (bille.getShader() == null) return; // pas encore de taille
        boolean actif = isEnabled();
        int alpha = actif ? 255 : 80;
        fond.setAlpha(alpha);
        anneau.setAlpha(alpha);
        texte.setAlpha(alpha);
        bille.setAlpha(alpha);

        // Socle, anneau extérieur et cercle intérieur de repère
        canvas.drawCircle(cx, cy, rayon, fond);
        canvas.drawCircle(cx, cy, rayon, anneau);
        canvas.drawCircle(cx, cy, rayonBille * 1.4f, repere);

        // Graduations aux quatre directions
        float g1 = rayon - dp(9), g2 = rayon - dp(3);
        canvas.drawLine(cx, cy - g1, cx, cy - g2, anneau);
        canvas.drawLine(cx, cy + g1, cx, cy + g2, anneau);
        canvas.drawLine(cx - g1, cy, cx - g2, cy, anneau);
        canvas.drawLine(cx + g1, cy, cx + g2, cy, anneau);

        float t = texte.getTextSize();
        float marge = rayon * 0.15f;
        texte.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(haut, cx, cy - rayon + marge + t, texte);
        canvas.drawText(bas, cx, cy + rayon - marge, texte);
        float milieu = cy + t / 3f;
        texte.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(gauche, cx - rayon + marge, milieu, texte);
        texte.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(droite, cx + rayon - marge, milieu, texte);

        // Halo puis bille, à la position du doigt
        position.setTranslate(billeX, billeY);
        if (actif) {
            halo.getShader().setLocalMatrix(position);
            canvas.drawCircle(billeX, billeY, rayonBille * 1.7f, halo);
        }
        bille.getShader().setLocalMatrix(position);
        canvas.drawCircle(billeX, billeY, rayonBille, bille);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // Le joystick garde le doigt pour lui (pas de défilement du parent)
                getParent().requestDisallowInterceptTouchEvent(true);
                deplacer(event.getX(), event.getY());
                return true;
            case MotionEvent.ACTION_MOVE:
                deplacer(event.getX(), event.getY());
                return true;
            case MotionEvent.ACTION_UP:
                performClick();
                // fallthrough
            case MotionEvent.ACTION_CANCEL:
                centrer();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    public void setEnabled(boolean enabled) {
        if (enabled == isEnabled()) return;
        super.setEnabled(enabled);
        centrer();
    }

    private void deplacer(float x, float y) {
        float dx = x - cx;
        float dy = y - cy;
        float max = rayon - rayonBille;
        float distance = (float) Math.hypot(dx, dy);
        boolean bordAtteint = distance >= max;
        if (bordAtteint && distance > 0) {
            dx = dx / distance * max;
            dy = dy / distance * max;
        }
        // Petite vibration quand on arrive au bord (vitesse maximale)
        if (bordAtteint && !auBord) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        auBord = bordAtteint;
        billeX = cx + dx;
        billeY = cy + dy;
        invalidate();
        if (listener != null && max > 0) listener.onMove(dx / max, -dy / max);
    }

    private void centrer() {
        billeX = cx;
        billeY = cy;
        auBord = false;
        invalidate();
        if (listener != null) listener.onMove(0f, 0f);
    }

    private static int avecAlpha(int couleur, int alpha) {
        return (couleur & 0x00FFFFFF) | (alpha << 24);
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}
