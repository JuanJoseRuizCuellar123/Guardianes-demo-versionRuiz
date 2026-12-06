package io.univalle.guardianes_demo;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

/**
 * Guardianes del Universo - versión mejorada.
 * Física estable, bloques sólidos, cristales, enemigos, puntos, vidas y Game Over.
 */
public class Main extends ApplicationAdapter {

    // ===================== MUNDO =====================
    private static final int ANCHO_MUNDO = 1820;
    private static final int ALTO_MUNDO = 1040;
    private static final float SUELO_Y = 370f;

    // ===================== FÍSICA =====================
    private static final float GRAVEDAD = -1500f;
    private static final float VELOCIDAD_SALTO = 560f;
    private static final float VEL_MAX = 280f;
    private static final float ACELERACION = 2200f;
    private static final float FRICCION = 2600f;
    private static final float TIEMPO_COYOTE = 0.10f;
    private static final float TIEMPO_BUFFER_SALTO = 0.12f;
    private static final float DT_MAX = 1f / 30f;

    // ===================== JUEGO =====================
    private static final int VIDAS_INICIALES = 3;
    private static final int PUNTOS_CRISTAL = 50;
    private static final int PUNTOS_ENEMIGO = 100;
    private static final float TIEMPO_INVULNERABLE = 1.5f;

    private enum Estado { MENU, JUGANDO, GAME_OVER, VICTORIA }

    private static class Enemigo {
        Rectangle r;
        float minX, maxX, dir = 1f, velocidad;
        boolean vivo = true;
        Enemigo(float x, float y, float minX, float maxX, float velocidad) {
            this.r = new Rectangle(x, y, 56, 56);
            this.minX = minX;
            this.maxX = maxX;
            this.velocidad = velocidad;
        }
    }

    private static class Cristal {
        Rectangle r;
        boolean recogido;
        float fase;
        Cristal(float x, float y) {
            r = new Rectangle(x, y, 32, 48);
            fase = MathUtils.random(0f, MathUtils.PI2);
        }
    }

    // ===================== DIBUJO =====================
    private SpriteBatch batch;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private BitmapFont fuente;
    private GlyphLayout layout;

    private Texture fondo;
    private Texture[] personajeWalk, personajeJump, personajeCrouch, bloques;
    private Texture texCristal, texEnemigo, texCorazon;
    private Texture personajeActual;

    private Texture btnIzquierdaActivo, btnIzquierdaInactivo, btnDerechaActivo, btnDerechaInactivo;
    private Texture btnArribaActivo, btnArribaInactivo, btnAbajoActivo, btnAbajoInactivo;
    private Rectangle rectBtnIzquierda, rectBtnDerecha, rectBtnArriba, rectBtnAbajo;

    // ===================== ENTRADA =====================
    private boolean botonIzq, botonDer, botonArriba, botonAbajo, arribaAnterior;
    private final Vector3 tempCoords = new Vector3();
    private boolean quiereSaltar, mantieneSalto, saltoSoltado;
    private float inputX;
    private boolean quiereAgacharse;
    private boolean reiniciarPresionado;

    // ===================== JUGADOR =====================
    private float posX, posY, velX, velY;
    private final float ancho = 50f, altoNormal = 70f, altoCrouch = 48f;
    private boolean enSuelo, agachado, mirandoDerecha = true;
    private float coyote, bufferSalto, invulnerable;

    // ===================== ANIMACIÓN =====================
    private int frameWalk;
    private float tiempoAnim;
    private static final float TIEMPO_FRAME = 0.12f;

    // ===================== NIVEL =====================
    private Array<Rectangle> plataformas;
    private Array<Integer> plataformasTipo;
    private Array<Cristal> cristales;
    private Array<Enemigo> enemigos;

    private int puntos, vidas;
    private Estado estado = Estado.MENU;
    private float tiempoTotal;

    // ===================== MENÚ Y AUDIO =====================
    private static final String[] ETIQUETAS_MENU = {"JUGAR", "MUSICA", "SALIR"};
    private final Rectangle[] rectMenu = new Rectangle[3];
    private int opcionMenu = 0;
    private boolean partidaEnCurso = false;
    private boolean musicaActiva = true;
    private Texture texPixel;
    private Music musicaMenu, musicaJuego;
    private Sound sfxSalto, sfxCristal, sfxPisar, sfxGolpe, sfxSelect, sfxGameOver, sfxVictoria;

    // =====================================================
    @Override
    public void create() {
        batch = new SpriteBatch();
        camera = new OrthographicCamera();
        viewport = new FitViewport(ANCHO_MUNDO, ALTO_MUNDO, camera);
        viewport.apply();
        camera.position.set(ANCHO_MUNDO / 2f, ALTO_MUNDO / 2f, 0);
        camera.update();

        fuente = new BitmapFont();
        fuente.getData().setScale(2.2f);
        layout = new GlyphLayout();

        fondo = cargar("background.png");

        personajeWalk = cargarVarias("characters/player/guardian/walk/walk_", 4);
        personajeJump = cargarVarias("characters/player/guardian/jump/jump_", 3);
        personajeCrouch = cargarVarias("characters/player/guardian/crouch/crouch_", 2);
        bloques = cargarVarias("blocks/block_", 4);

        btnIzquierdaActivo = cargar("buttons/izquierda_activo.png");
        btnIzquierdaInactivo = cargar("buttons/izquierda_inactivo.png");
        btnDerechaActivo = cargar("buttons/derecha_activo.png");
        btnDerechaInactivo = cargar("buttons/derecha_inactivo.png");
        btnArribaActivo = cargar("buttons/arriba_activo.png");
        btnArribaInactivo = cargar("buttons/arriba_inactivo.png");
        btnAbajoActivo = cargar("buttons/abajo_activo.png");
        btnAbajoInactivo = cargar("buttons/abajo_inactivo.png");

        rectBtnIzquierda = new Rectangle(80, 80, 160, 160);
        rectBtnDerecha = new Rectangle(280, 80, 160, 160);
        rectBtnAbajo = new Rectangle(1360, 80, 160, 160);
        rectBtnArriba = new Rectangle(1560, 240, 160, 160);

        crearTexturasGeneradas();
        cargarAudio();
        for (int i = 0; i < rectMenu.length; i++) {
            rectMenu[i] = new Rectangle((ANCHO_MUNDO - 600) / 2f, 560 - i * 140, 600, 110);
        }
        reiniciarJuego();
        estado = Estado.MENU;
        partidaEnCurso = false;
    }

    private void cargarAudio() {
        musicaMenu = Gdx.audio.newMusic(Gdx.files.internal("audio/musica_menu.ogg"));
        musicaMenu.setLooping(true);
        musicaMenu.setVolume(0.6f);
        musicaJuego = Gdx.audio.newMusic(Gdx.files.internal("audio/musica_juego.ogg"));
        musicaJuego.setLooping(true);
        musicaJuego.setVolume(0.5f);
        sfxSalto = Gdx.audio.newSound(Gdx.files.internal("audio/sfx_salto.wav"));
        sfxCristal = Gdx.audio.newSound(Gdx.files.internal("audio/sfx_cristal.wav"));
        sfxPisar = Gdx.audio.newSound(Gdx.files.internal("audio/sfx_pisar.wav"));
        sfxGolpe = Gdx.audio.newSound(Gdx.files.internal("audio/sfx_golpe.wav"));
        sfxSelect = Gdx.audio.newSound(Gdx.files.internal("audio/sfx_select.wav"));
        sfxGameOver = Gdx.audio.newSound(Gdx.files.internal("audio/sfx_gameover.wav"));
        sfxVictoria = Gdx.audio.newSound(Gdx.files.internal("audio/sfx_victoria.wav"));
    }

    private void sonido(Sound s) {
        if (musicaActiva) s.play(0.8f);
    }

    /** Reproduce la música que corresponde al estado actual. */
    private void actualizarMusica() {
        Music deseada = null;
        if (musicaActiva) {
            if (estado == Estado.MENU) deseada = musicaMenu;
            else if (estado == Estado.JUGANDO) deseada = musicaJuego;
        }
        if (musicaMenu != deseada && musicaMenu.isPlaying()) musicaMenu.pause();
        if (musicaJuego != deseada && musicaJuego.isPlaying()) musicaJuego.pause();
        if (deseada != null && !deseada.isPlaying()) deseada.play();
    }

    private Texture cargar(String ruta) {
        Texture t = new Texture(ruta);
        t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return t;
    }

    private Texture[] cargarVarias(String prefijo, int n) {
        Texture[] arr = new Texture[n];
        for (int i = 0; i < n; i++) arr[i] = cargar(prefijo + (i + 1) + ".png");
        return arr;
    }

    // Texturas pixel-art creadas por código (no requieren archivos nuevos)
    private void crearTexturasGeneradas() {
        // Cristal 16x24
        Pixmap p = new Pixmap(16, 24, Pixmap.Format.RGBA8888);
        p.setColor(0.62f, 0.35f, 1f, 1f);
        p.fillTriangle(8, 0, 0, 8, 15, 8);
        p.fillRectangle(0, 8, 16, 5);
        p.fillTriangle(0, 13, 15, 13, 8, 23);
        p.setColor(0.85f, 0.7f, 1f, 1f);
        p.fillTriangle(8, 1, 4, 8, 8, 8);
        p.fillRectangle(3, 9, 3, 3);
        texCristal = pixelada(p);

        // Enemigo robot 16x16
        p = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        p.setColor(0.85f, 0.2f, 0.2f, 1f);
        p.fillRectangle(7, 0, 2, 2);
        p.setColor(0.45f, 0.5f, 0.58f, 1f);
        p.fillRectangle(7, 2, 2, 1);
        p.fillRectangle(2, 3, 12, 8);
        p.setColor(0.18f, 0.2f, 0.26f, 1f);
        p.fillRectangle(3, 4, 10, 6);
        p.setColor(1f, 0.15f, 0.15f, 1f);
        p.fillRectangle(4, 5, 3, 3);
        p.fillRectangle(9, 5, 3, 3);
        p.setColor(0.3f, 0.34f, 0.42f, 1f);
        p.fillRectangle(3, 11, 10, 4);
        p.fillRectangle(2, 15, 4, 1);
        p.fillRectangle(10, 15, 4, 1);
        texEnemigo = pixelada(p);

        // Píxel blanco 1x1 (para botones y fondos del menú)
        p = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        p.setColor(Color.WHITE);
        p.fill();
        texPixel = pixelada(p);

        // Corazón 16x16
        p = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        p.setColor(0.95f, 0.15f, 0.25f, 1f);
        p.fillCircle(4, 5, 4);
        p.fillCircle(11, 5, 4);
        p.fillTriangle(0, 7, 15, 7, 7, 15);
        texCorazon = pixelada(p);
    }

    private Texture pixelada(Pixmap p) {
        Texture t = new Texture(p);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        p.dispose();
        return t;
    }

    // =====================================================
    // NIVEL
    // =====================================================
    private void reiniciarJuego() {
        plataformas = new Array<>();
        plataformasTipo = new Array<>();
        addBloque(700, 400, 0);
        addBloque(800, 450, 1);
        addBloque(900, 500, 2);
        addBloque(1000, 370, 3);
        addBloque(1150, 440, 1);
        addBloque(1200, 440, 1);

        cristales = new Array<>();
        float[][] pos = {
            {300, 385}, {450, 385}, {708, 470}, {808, 520}, {908, 570},
            {1008, 440}, {1160, 530}, {1250, 520}, {1400, 385}, {1500, 385}
        };
        for (float[] c : pos) cristales.add(new Cristal(c[0], c[1]));

        enemigos = new Array<>();
        enemigos.add(new Enemigo(450, SUELO_Y, 350, 640, 90));
        enemigos.add(new Enemigo(1300, SUELO_Y, 1100, 1480, 110));

        posX = 100;
        posY = SUELO_Y;
        velX = velY = 0;
        enSuelo = true;
        agachado = false;
        invulnerable = 0;
        puntos = 0;
        vidas = VIDAS_INICIALES;
        tiempoTotal = 0;
        estado = Estado.JUGANDO;
        partidaEnCurso = true;
        personajeActual = personajeWalk[0];
    }

    private void addBloque(float x, float y, int tipo) {
        plataformas.add(new Rectangle(x, y, 50, 50));
        plataformasTipo.add(tipo);
    }

    // =====================================================
    // CICLO PRINCIPAL
    // =====================================================
    @Override
    public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), DT_MAX);

        leerEntrada();

        if (estado == Estado.MENU) {
            actualizarMenu();
        } else if (estado == Estado.JUGANDO) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
                estado = Estado.MENU;
            }
            tiempoTotal += dt;
            actualizarJugador(dt);
            actualizarEnemigos(dt);
            actualizarCristales();
            actualizarAnimacion(dt);
            if (vidas <= 0) {
                estado = Estado.GAME_OVER;
                partidaEnCurso = false;
                sonido(sfxGameOver);
            } else if (todosRecogidos()) {
                estado = Estado.VICTORIA;
                partidaEnCurso = false;
                sonido(sfxVictoria);
            }
        } else {
            // GAME_OVER o VICTORIA
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.BACK)) {
                estado = Estado.MENU;
            } else if (reiniciarPresionado) {
                reiniciarJuego();
            }
        }

        actualizarMusica();
        dibujar();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
    }

    // =====================================================
    // MENÚ
    // =====================================================
    private void actualizarMenu() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            opcionMenu = (opcionMenu + 1) % ETIQUETAS_MENU.length;
            sonido(sfxSelect);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            opcionMenu = (opcionMenu + ETIQUETAS_MENU.length - 1) % ETIQUETAS_MENU.length;
            sonido(sfxSelect);
        }

        boolean elegir = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);

        if (Gdx.input.justTouched()) {
            tempCoords.set(Gdx.input.getX(), Gdx.input.getY(), 0);
            viewport.unproject(tempCoords);
            for (int i = 0; i < rectMenu.length; i++) {
                if (rectMenu[i].contains(tempCoords.x, tempCoords.y)) {
                    opcionMenu = i;
                    elegir = true;
                }
            }
        }

        if (elegir) ejecutarOpcion(opcionMenu);
    }

    private void ejecutarOpcion(int opcion) {
        if (opcion == 0) {
            sonido(sfxSelect);
            if (partidaEnCurso) estado = Estado.JUGANDO;
            else reiniciarJuego();
        } else if (opcion == 1) {
            musicaActiva = !musicaActiva;
            sonido(sfxSelect);
        } else {
            Gdx.app.exit();
        }
    }

    // =====================================================
    // ENTRADA
    // =====================================================
    private void leerEntrada() {
        botonIzq = botonDer = botonArriba = botonAbajo = false;
        boolean tocoPantalla = false;

        for (int i = 0; i < 10; i++) {
            if (!Gdx.input.isTouched(i)) continue;
            tocoPantalla = true;
            tempCoords.set(Gdx.input.getX(i), Gdx.input.getY(i), 0);
            viewport.unproject(tempCoords);
            if (rectBtnIzquierda.contains(tempCoords.x, tempCoords.y)) botonIzq = true;
            if (rectBtnDerecha.contains(tempCoords.x, tempCoords.y)) botonDer = true;
            if (rectBtnArriba.contains(tempCoords.x, tempCoords.y)) botonArriba = true;
            if (rectBtnAbajo.contains(tempCoords.x, tempCoords.y)) botonAbajo = true;
        }

        boolean izq = Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A) || botonIzq;
        boolean der = Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D) || botonDer;
        inputX = (der ? 1f : 0f) - (izq ? 1f : 0f);

        quiereAgacharse = Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S) || botonAbajo;

        boolean saltoTecla = Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)
            || Gdx.input.isKeyPressed(Input.Keys.SPACE);
        boolean saltoAhora = saltoTecla || botonArriba;
        boolean saltoJust = Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)
            || Gdx.input.isKeyJustPressed(Input.Keys.SPACE) || (botonArriba && !arribaAnterior);

        quiereSaltar = saltoJust;
        saltoSoltado = !saltoAhora;
        mantieneSalto = saltoAhora;
        arribaAnterior = botonArriba;

        reiniciarPresionado = Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
            || Gdx.input.isKeyJustPressed(Input.Keys.R)
            || (tocoPantalla && Gdx.input.justTouched());
    }

    // =====================================================
    // JUGADOR: movimiento y colisiones (eje X, luego eje Y)
    // =====================================================
    private float altoActual() {
        return agachado ? altoCrouch : altoNormal;
    }

    private boolean choca(float x, float y, float w, float h) {
        // Pequeño margen vertical para no "pegarse" al suelo de un bloque
        for (int i = 0; i < plataformas.size; i++) {
            Rectangle b = plataformas.get(i);
            if (x < b.x + b.width && x + w > b.x && y + 0.5f < b.y + b.height && y + h - 0.5f > b.y) {
                return true;
            }
        }
        return false;
    }

    private void actualizarJugador(float dt) {
        // --- Agacharse (solo en suelo; no se levanta si hay techo encima) ---
        if (enSuelo && quiereAgacharse) {
            agachado = true;
        } else if (agachado && !quiereAgacharse && !choca(posX, posY, ancho, altoNormal)) {
            agachado = false;
        } else if (agachado && !enSuelo) {
            if (!choca(posX, posY, ancho, altoNormal)) agachado = false;
        }

        // --- Velocidad horizontal con aceleración suave ---
        float vMax = agachado ? VEL_MAX * 0.4f : VEL_MAX;
        if (inputX != 0) {
            velX = MathUtils.clamp(velX + inputX * ACELERACION * dt, -vMax, vMax);
            mirandoDerecha = inputX > 0;
        } else {
            float f = FRICCION * dt;
            if (Math.abs(velX) <= f) velX = 0;
            else velX -= Math.signum(velX) * f;
        }
        if (Math.abs(velX) > vMax) velX = Math.signum(velX) * vMax;

        // --- Salto con coyote time y buffer ---
        coyote = enSuelo ? TIEMPO_COYOTE : coyote - dt;
        bufferSalto = quiereSaltar ? TIEMPO_BUFFER_SALTO : bufferSalto - dt;

        if (bufferSalto > 0 && coyote > 0 && !agachado) {
            velY = VELOCIDAD_SALTO;
            sonido(sfxSalto);
            enSuelo = false;
            coyote = 0;
            bufferSalto = 0;
        }
        // Salto variable: soltar el botón corta el salto
        if (saltoSoltado && velY > 0) velY *= 0.55f;

        // --- Eje X ---
        float h = altoActual();
        posX += velX * dt;
        for (int i = 0; i < plataformas.size; i++) {
            Rectangle b = plataformas.get(i);
            if (posX < b.x + b.width && posX + ancho > b.x
                && posY + 0.5f < b.y + b.height && posY + h - 0.5f > b.y) {
                if (velX > 0) posX = b.x - ancho;
                else if (velX < 0) posX = b.x + b.width;
                velX = 0;
            }
        }
        posX = MathUtils.clamp(posX, 0, ANCHO_MUNDO - ancho);

        // --- Eje Y ---
        velY += GRAVEDAD * dt;
        if (velY < -1200f) velY = -1200f;
        posY += velY * dt;
        enSuelo = false;

        for (int i = 0; i < plataformas.size; i++) {
            Rectangle b = plataformas.get(i);
            if (posX < b.x + b.width && posX + ancho > b.x
                && posY < b.y + b.height && posY + h > b.y) {
                if (velY <= 0) {
                    posY = b.y + b.height;
                    enSuelo = true;
                } else {
                    posY = b.y - h; // golpe con la cabeza
                }
                velY = 0;
            }
        }

        if (posY <= SUELO_Y) {
            posY = SUELO_Y;
            velY = 0;
            enSuelo = true;
        }

        if (invulnerable > 0) invulnerable -= dt;
    }

    // =====================================================
    // ENEMIGOS
    // =====================================================
    private void actualizarEnemigos(float dt) {
        Rectangle jugador = new Rectangle(posX + 6, posY, ancho - 12, altoActual());

        for (int i = 0; i < enemigos.size; i++) {
            Enemigo e = enemigos.get(i);
            if (!e.vivo) continue;

            e.r.x += e.dir * e.velocidad * dt;
            if (e.r.x < e.minX) { e.r.x = e.minX; e.dir = 1f; }
            if (e.r.x + e.r.width > e.maxX) { e.r.x = e.maxX - e.r.width; e.dir = -1f; }

            if (jugador.overlaps(e.r)) {
                boolean pisada = velY < 0 && posY > e.r.y + e.r.height * 0.55f;
                if (pisada) {
                    e.vivo = false;
                    puntos += PUNTOS_ENEMIGO;
                    sonido(sfxPisar);
                    velY = VELOCIDAD_SALTO * 0.7f;
                    enSuelo = false;
                } else if (invulnerable <= 0) {
                    vidas--;
                    sonido(sfxGolpe);
                    invulnerable = TIEMPO_INVULNERABLE;
                    velY = 350f;
                    velX = (posX + ancho / 2f < e.r.x + e.r.width / 2f) ? -320f : 320f;
                    enSuelo = false;
                }
            }
        }
    }

    // =====================================================
    // CRISTALES
    // =====================================================
    private void actualizarCristales() {
        Rectangle jugador = new Rectangle(posX, posY, ancho, altoActual());
        for (int i = 0; i < cristales.size; i++) {
            Cristal c = cristales.get(i);
            if (!c.recogido && jugador.overlaps(c.r)) {
                c.recogido = true;
                puntos += PUNTOS_CRISTAL;
                sonido(sfxCristal);
            }
        }
    }

    private boolean todosRecogidos() {
        for (int i = 0; i < cristales.size; i++) {
            if (!cristales.get(i).recogido) return false;
        }
        return true;
    }

    // =====================================================
    // ANIMACIÓN
    // =====================================================
    private void actualizarAnimacion(float dt) {
        if (!enSuelo) {
            int idx = velY > 150 ? 0 : (velY > -150 ? 1 : 2);
            personajeActual = personajeJump[idx];
        } else if (agachado) {
            personajeActual = personajeCrouch[1];
        } else if (Math.abs(velX) > 20f) {
            tiempoAnim += dt;
            if (tiempoAnim >= TIEMPO_FRAME) {
                tiempoAnim = 0;
                frameWalk = (frameWalk + 1) % personajeWalk.length;
            }
            personajeActual = personajeWalk[frameWalk];
        } else {
            frameWalk = 0;
            tiempoAnim = 0;
            personajeActual = personajeWalk[0];
        }
    }

    // =====================================================
    // DIBUJO
    // =====================================================
    private void dibujar() {
        ScreenUtils.clear(0.15f, 0.15f, 0.2f, 1f);
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        batch.draw(fondo, 0, 0, ANCHO_MUNDO, ALTO_MUNDO);

        for (int i = 0; i < plataformas.size; i++) {
            Rectangle p = plataformas.get(i);
            batch.draw(bloques[plataformasTipo.get(i)], p.x, p.y, p.width, p.height);
        }

        for (int i = 0; i < cristales.size; i++) {
            Cristal c = cristales.get(i);
            if (c.recogido) continue;
            float flota = MathUtils.sin(tiempoTotal * 3f + c.fase) * 6f;
            batch.draw(texCristal, c.r.x, c.r.y + flota, c.r.width, c.r.height);
        }

        for (int i = 0; i < enemigos.size; i++) {
            Enemigo e = enemigos.get(i);
            if (!e.vivo) continue;
            batch.draw(texEnemigo, e.r.x, e.r.y, e.r.width, e.r.height,
                0, 0, texEnemigo.getWidth(), texEnemigo.getHeight(), e.dir < 0, false);
        }

        // Personaje (parpadea si es invulnerable)
        boolean visible = invulnerable <= 0 || ((int) (invulnerable * 12f)) % 2 == 0;
        if (visible) {
            batch.draw(personajeActual, posX, posY, ancho, altoActual(),
                0, 0, personajeActual.getWidth(), personajeActual.getHeight(),
                !mirandoDerecha, false);
        }

        if (estado == Estado.MENU) {
            dibujarMenu();
            batch.end();
            return;
        }

        // Botones táctiles
        batch.setColor(1f, 1f, 1f, 0.85f);
        dibujarBoton(botonIzq ? btnIzquierdaActivo : btnIzquierdaInactivo, rectBtnIzquierda);
        dibujarBoton(botonDer ? btnDerechaActivo : btnDerechaInactivo, rectBtnDerecha);
        dibujarBoton(botonAbajo ? btnAbajoActivo : btnAbajoInactivo, rectBtnAbajo);
        dibujarBoton(botonArriba ? btnArribaActivo : btnArribaInactivo, rectBtnArriba);
        batch.setColor(Color.WHITE);

        dibujarHud();

        if (estado == Estado.GAME_OVER) {
            textoCentrado("GAME OVER", ALTO_MUNDO / 2f + 60, Color.SCARLET);
            textoCentrado("Puntos: " + puntos, ALTO_MUNDO / 2f, Color.WHITE);
            textoCentrado("Toca la pantalla o pulsa ENTER para reiniciar", ALTO_MUNDO / 2f - 60, Color.LIGHT_GRAY);
        } else if (estado == Estado.VICTORIA) {
            textoCentrado("MISION CUMPLIDA!", ALTO_MUNDO / 2f + 60, Color.GOLD);
            textoCentrado("Puntos: " + puntos, ALTO_MUNDO / 2f, Color.WHITE);
            textoCentrado("Toca la pantalla o pulsa ENTER para jugar otra vez", ALTO_MUNDO / 2f - 60, Color.LIGHT_GRAY);
        }

        batch.end();
    }

    private void dibujarMenu() {
        // Oscurecer el fondo
        batch.setColor(0f, 0f, 0.08f, 0.65f);
        batch.draw(texPixel, 0, 0, ANCHO_MUNDO, ALTO_MUNDO);
        batch.setColor(Color.WHITE);

        // Título
        fuente.getData().setScale(4.5f);
        textoCentrado("GUARDIANES DEL UNIVERSO", 880, Color.CYAN);
        fuente.getData().setScale(2.2f);

        for (int i = 0; i < rectMenu.length; i++) {
            Rectangle r = rectMenu[i];
            boolean sel = i == opcionMenu;
            batch.setColor(sel ? 0.45f : 0.15f, sel ? 0.3f : 0.2f, sel ? 0.95f : 0.4f, 0.9f);
            batch.draw(texPixel, r.x, r.y, r.width, r.height);
            batch.setColor(sel ? 1f : 0.5f, sel ? 1f : 0.6f, 1f, 1f);
            batch.draw(texPixel, r.x, r.y, r.width, 4);
            batch.draw(texPixel, r.x, r.y + r.height - 4, r.width, 4);
            batch.draw(texPixel, r.x, r.y, 4, r.height);
            batch.draw(texPixel, r.x + r.width - 4, r.y, 4, r.height);
            batch.setColor(Color.WHITE);

            String txt = ETIQUETAS_MENU[i];
            if (i == 0 && partidaEnCurso) txt = "CONTINUAR";
            if (i == 1) txt = musicaActiva ? "MUSICA: SI" : "MUSICA: NO";
            layout.setText(fuente, txt);
            fuente.setColor(sel ? Color.WHITE : Color.LIGHT_GRAY);
            fuente.draw(batch, txt, r.x + (r.width - layout.width) / 2f,
                r.y + (r.height + layout.height) / 2f);
        }
        fuente.setColor(Color.WHITE);

        textoCentrado("Flechas/WASD: mover   Espacio: saltar   ESC: menu", 150, Color.LIGHT_GRAY);
    }

    private void dibujarBoton(Texture t, Rectangle r) {
        batch.draw(t, r.x, r.y, r.width, r.height);
    }

    private void dibujarHud() {
        for (int i = 0; i < vidas; i++) {
            batch.draw(texCorazon, 40 + i * 64, ALTO_MUNDO - 90, 52, 52);
        }
        fuente.setColor(Color.WHITE);
        String txt = "PUNTOS " + puntos;
        layout.setText(fuente, txt);
        fuente.draw(batch, txt, ANCHO_MUNDO - 40 - layout.width, ALTO_MUNDO - 40);

        int total = cristales.size, rec = 0;
        for (int i = 0; i < total; i++) if (cristales.get(i).recogido) rec++;
        String cr = "CRISTALES " + rec + "/" + total;
        layout.setText(fuente, cr);
        fuente.setColor(0.8f, 0.6f, 1f, 1f);
        fuente.draw(batch, cr, ANCHO_MUNDO - 40 - layout.width, ALTO_MUNDO - 90);
        fuente.setColor(Color.WHITE);
    }

    private void textoCentrado(String txt, float y, Color color) {
        fuente.setColor(color);
        layout.setText(fuente, txt);
        fuente.draw(batch, txt, (ANCHO_MUNDO - layout.width) / 2f, y);
        fuente.setColor(Color.WHITE);
    }

    // =====================================================
    // LIBERAR MEMORIA
    // =====================================================
    @Override
    public void dispose() {
        batch.dispose();
        fuente.dispose();
        fondo.dispose();
        for (Texture t : personajeWalk) t.dispose();
        for (Texture t : personajeJump) t.dispose();
        for (Texture t : personajeCrouch) t.dispose();
        for (Texture t : bloques) t.dispose();
        texCristal.dispose();
        texEnemigo.dispose();
        texCorazon.dispose();
        texPixel.dispose();
        musicaMenu.dispose();
        musicaJuego.dispose();
        sfxSalto.dispose();
        sfxCristal.dispose();
        sfxPisar.dispose();
        sfxGolpe.dispose();
        sfxSelect.dispose();
        sfxGameOver.dispose();
        sfxVictoria.dispose();
        btnIzquierdaActivo.dispose();
        btnIzquierdaInactivo.dispose();
        btnDerechaActivo.dispose();
        btnDerechaInactivo.dispose();
        btnArribaActivo.dispose();
        btnArribaInactivo.dispose();
        btnAbajoActivo.dispose();
        btnAbajoInactivo.dispose();
    }
}
