package com.voxelcraft.game

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.VertexAttributes.Usage
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelBatch
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import kotlin.math.sin

class Game3D : ApplicationAdapter() {
    lateinit var modelBatch: ModelBatch
    lateinit var environment: Environment
    lateinit var cam: PerspectiveCamera
    val instances = mutableListOf<ModelInstance>()

    lateinit var spriteBatch: SpriteBatch
    lateinit var font: BitmapFont
    lateinit var shapeRenderer: ShapeRenderer

    // کنترل‌ها و فیزیک
    var velocity = Vector3(0f, 0f, 0f) // سرعت بازیکن (برای جاذبه)
    var isGrounded = false
    val gravity = -25f
    var moveDirection = Vector2(0f, 0f)
    var touchLeftId = -1
    var touchRightId = -1
    var joystickOrigin = Vector2()
    val cameraSpeed = 0.2f
    val moveSpeed = 8f

    // ذخیره ارتفاع زمین برای تشخیص برخورد
    val heightMap = HashMap<String, Int>()

    override fun create() {
        modelBatch = ModelBatch()
        spriteBatch = SpriteBatch()
        shapeRenderer = ShapeRenderer()
        font = BitmapFont()
        font.data.setScale(1.5f)

        // ۱. تنظیمات محیط: نور خورشید + مه (Fog) برای عمق دادن به بازی
        environment = Environment().apply {
            set(ColorAttribute(ColorAttribute.AmbientLight, 0.6f, 0.6f, 0.6f, 1f))
            add(DirectionalLight().set(Color.WHITE, -1f, -0.8f, -0.2f))
            // مه آبی روشن که اشیای دور رو محو می‌کنه
            set(ColorAttribute(ColorAttribute.Fog, 0.5f, 0.7f, 1f, 1f))
        }

        cam = PerspectiveCamera(70f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        cam.position.set(0f, 20f, 0f) // از آسمون شروع می‌کنیم که با جاذبه بیفتیم پایین
        cam.lookAt(10f, 20f, 10f)
        cam.near = 0.1f
        cam.far = 100f // برد دید رو محدود می‌کنیم تا مه کار کنه
        cam.update()

        generateWorld()
        setupControls()
    }

    // ساخت تکسچر شبیه ماینکرفت با Pixmap
    private fun createProceduralTexture(r: Float, g: Float, b: Float): Texture {
        val pixmap = Pixmap(16, 16, Pixmap.Format.RGBA8888)
        pixmap.setColor(r, g, b, 1f)
        pixmap.fill()
        // اضافه کردن نویز (نقطه نقطه) برای طبیعی تر شدن
        for (i in 0 until 16) {
            for (j in 0 until 16) {
                if (MathUtils.randomBoolean(0.3f)) {
                    pixmap.setColor(r * 0.8f, g * 0.8f, b * 0.8f, 1f)
                    pixmap.drawPixel(i, j)
                }
            }
        }
        return Texture(pixmap)
    }

    private fun generateWorld() {
        val modelBuilder = ModelBuilder()
        
        // ساخت تکسچرها
        val grassTex = createProceduralTexture(0.3f, 0.7f, 0.2f) // سبز چمنی
        val dirtTex = createProceduralTexture(0.5f, 0.3f, 0.15f) // قهوه‌ای خاکی
        val woodTex = createProceduralTexture(0.4f, 0.2f, 0.1f)  // تنه درخت
        val leafTex = createProceduralTexture(0.1f, 0.5f, 0.1f)  // برگ درخت

        val grassModel = modelBuilder.createBox(1f, 1f, 1f, Material(TextureAttribute.createDiffuse(grassTex)), (Usage.Position or Usage.Normal or Usage.TextureCoordinates).toLong())
        val dirtModel = modelBuilder.createBox(1f, 1f, 1f, Material(TextureAttribute.createDiffuse(dirtTex)), (Usage.Position or Usage.Normal or Usage.TextureCoordinates).toLong())
        val woodModel = modelBuilder.createBox(1f, 1f, 1f, Material(TextureAttribute.createDiffuse(woodTex)), (Usage.Position or Usage.Normal or Usage.TextureCoordinates).toLong())
        val leafModel = modelBuilder.createBox(1f, 1f, 1f, Material(TextureAttribute.createDiffuse(leafTex)), (Usage.Position or Usage.Normal or Usage.TextureCoordinates).toLong())

        for (x in -20..20) {
            for (z in -20..20) {
                val height = (sin(x.toFloat() / 3f) * 3 + sin(z.toFloat() / 3f) * 3).toInt()
                heightMap["$x,$z"] = height // ذخیره ارتفاع برای فیزیک
                
                // چمن
                val grass = ModelInstance(grassModel)
                grass.transform.setToTranslation(x.toFloat(), height.toFloat(), z.toFloat())
                instances.add(grass)

                // خاک زیر چمن
                for (y in height - 1 downTo 0) {
                    val dirt = ModelInstance(dirtModel)
                    dirt.transform.setToTranslation(x.toFloat(), y.toFloat(), z.toFloat())
                    instances.add(dirt)
                }

                // درختان
                if (MathUtils.randomBoolean(0.06f) && height > 1) {
                    for (y in 1..3) {
                        val wood = ModelInstance(woodModel)
                        wood.transform.setToTranslation(x.toFloat(), (height + y).toFloat(), z.toFloat())
                        instances.add(wood)
                    }
                    for (lx in -1..1) {
                        for (ly in 2..4) {
                            for (lz in -1..1) {
                                val leaf = ModelInstance(leafModel)
                                leaf.transform.setToTranslation((x + lx).toFloat(), (height + ly).toFloat(), (z + lz).toFloat())
                                instances.add(leaf)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun setupControls() {
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (screenX < Gdx.graphics.width / 2) {
                    if (touchLeftId == -1) {
                        touchLeftId = pointer
                        joystickOrigin.set(screenX.toFloat(), screenY.toFloat())
                    }
                } else {
                    if (touchRightId == -1) touchRightId = pointer
                }
                return true
            }

            override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
                if (pointer == touchLeftId) {
                    val dx = screenX - joystickOrigin.x
                    val dy = screenY - joystickOrigin.y
                    moveDirection.set(dx, dy).nor()
                } else if (pointer == touchRightId) {
                    val deltaX = Gdx.input.getDeltaX(pointer)
                    val deltaY = Gdx.input.getDeltaY(pointer)
                    cam.rotate(Vector3.Y, -deltaX * cameraSpeed)
                    val rightVector = Vector3(cam.direction).crs(Vector3.Y).nor()
                    cam.rotate(rightVector, -deltaY * cameraSpeed) // رفع باگ معکوس بودن
                    cam.update()
                }
                return true
            }

            override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (pointer == touchLeftId) { touchLeftId = -1; moveDirection.set(0f, 0f) }
                if (pointer == touchRightId) touchRightId = -1
                return true
            }
        }
    }

    override fun render() {
        val delta = Gdx.graphics.deltaTime

        // 🚀 فیزیک: اعمال جاذبه
        velocity.y += gravity * delta
        
        // حرکت افقی
        if (moveDirection.len() > 0.1f) {
            val forward = Vector3(cam.direction.x, 0f, cam.direction.z).nor()
            val right = Vector3(cam.direction).crs(Vector3.Y).nor()
            val moveVec = Vector3(forward).scl(-moveDirection.y).add(right.scl(moveDirection.x)).nor()
            velocity.x = moveVec.x * moveSpeed
            velocity.z = moveVec.z * moveSpeed
        } else {
            velocity.x = 0f
            velocity.z = 0f
        }

        // اعمال سرعت به موقعیت
        cam.position.add(velocity.x * delta, velocity.y * delta, velocity.z * delta)

        // 🌍 تشخیص برخورد با زمین (Collision)
        val blockX = MathUtils.round(cam.position.x)
        val blockZ = MathUtils.round(cam.position.z)
        val terrainHeight = heightMap["$blockX,$blockZ"] ?: 0

        // اگر بازیکن پایین‌تر از سطح بلاک رفت، بذارش روی بلاک
        if (cam.position.y < terrainHeight + 1.6f) { // 1.6f = قد چشم بازیکن
            cam.position.y = terrainHeight + 1.6f
            velocity.y = 0f // توقف سقوط
            isGrounded = true
        } else {
            isGrounded = false
        }

        Gdx.gl.glViewport(0, 0, Gdx.graphics.width, Gdx.graphics.height)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        Gdx.gl.glClearColor(0.5f, 0.7f, 1f, 1f)

        modelBatch.begin(cam)
        for (instance in instances) {
            modelBatch.render(instance, environment)
        }
        modelBatch.end()

        drawHUD()
    }

    private fun drawHUD() {
        // کراس‌هیر (نقطه وسط صفحه)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        shapeRenderer.color = Color.WHITE
        shapeRenderer.rect(Gdx.graphics.width / 2f - 2f, Gdx.graphics.height / 2f - 10f, 4f, 20f)
        shapeRenderer.rect(Gdx.graphics.width / 2f - 10f, Gdx.graphics.height / 2f - 2f, 20f, 4f)
        
        // جوی‌استیک لمسی (اگه لمس کنی نشون داده میشه)
        if (touchLeftId != -1) {
            shapeRenderer.color = Color(1f, 1f, 1f, 0.3f)
            shapeRenderer.circle(joystickOrigin.x, Gdx.graphics.height - joystickOrigin.y, 60f)
            shapeRenderer.color = Color(1f, 1f, 1f, 0.6f)
            shapeRenderer.circle(joystickOrigin.x + moveDirection.x * 40f, Gdx.graphics.height - joystickOrigin.y + moveDirection.y * 40f, 30f)
        }
        shapeRenderer.end()

        // متن مختصات
        spriteBatch.begin()
        val coords = "X: ${cam.position.x.toInt()}  Y: ${cam.position.y.toInt()}  Z: ${cam.position.z.toInt()}"
        font.draw(spriteBatch, coords, 20f, Gdx.graphics.height - 20f)
        spriteBatch.end()
    }

    override fun dispose() {
        modelBatch.dispose()
        spriteBatch.dispose()
        shapeRenderer.dispose()
        font.dispose()
    }
}
