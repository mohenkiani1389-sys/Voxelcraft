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
import com.badlogic.gdx.math.Intersector
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.math.collision.BoundingBox
import com.badlogic.gdx.math.collision.Ray
import kotlin.math.sin

class Game3D : ApplicationAdapter() {
    lateinit var modelBatch: ModelBatch
    lateinit var environment: Environment
    lateinit var cam: PerspectiveCamera
    lateinit var shapeRenderer: ShapeRenderer
    lateinit var spriteBatch: SpriteBatch
    lateinit var font: BitmapFont

    val blocks = HashMap<String, ModelInstance>()
    val blocksList = mutableListOf<ModelInstance>()
    lateinit var grassBlockModel: Model
    lateinit var dirtBlockModel: Model

    // فیزیک بازیکن
    var velocity = Vector3(0f, 0f, 0f)
    var isGrounded = false
    val gravity = -30f
    val jumpForce = 12f
    val moveSpeed = 6f
    val playerHeight = 1.6f

    // کنترل‌ها
    var btnUp = false
    var btnDown = false
    var btnLeft = false
    var btnRight = false
    var btnJumpPressed = false
    var btnBreakPressed = false
    var btnPlacePressed = false

    // تنظیمات دکمه‌ها
    val btnSize = 120f
    val dpadMargin = 50f
    val actionMargin = 50f
    var touchRightId = -1
    val cameraSpeed = 0.2f

    override fun create() {
        modelBatch = ModelBatch()
        shapeRenderer = ShapeRenderer()
        spriteBatch = SpriteBatch()
        font = BitmapFont()
        font.data.setScale(1.5f)

        environment = Environment().apply {
            set(ColorAttribute(ColorAttribute.AmbientLight, 0.6f, 0.6f, 0.6f, 1f))
            add(DirectionalLight().set(Color.WHITE, -1f, -0.8f, -0.2f))
            set(ColorAttribute(ColorAttribute.Fog, 0.5f, 0.7f, 1f, 1f))
        }

        cam = PerspectiveCamera(70f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        cam.position.set(0f, 25f, 0f)
        cam.lookAt(10f, 25f, 10f)
        cam.near = 0.1f
        cam.far = 100f
        cam.update()

        createBlocksAndTextures()
        generateWorld()
        setupControls()
    }

    // ساخت تکسچر دقیقاً مثل ماینکرفت (روی سر سبز، از بغل خاک با نوار سبز)
    private fun createTextures(): Triple<Texture, Texture, Texture> {
        val pixmapTop = Pixmap(16, 16, Pixmap.Format.RGBA8888)
        val pixmapSide = Pixmap(16, 16, Pixmap.Format.RGBA8888)
        val pixmapBottom = Pixmap(16, 16, Pixmap.Format.RGBA8888)

        // رنگ‌ها
        val grassGreen = Color(0.4f, 0.8f, 0.2f, 1f)
        val dirtBrown = Color(0.5f, 0.3f, 0.15f, 1f)

        // ۱. تکسچر بالای بلاک (چمن)
        pixmapTop.setColor(grassGreen)
        pixmapTop.fill()
        for (i in 0 until 16) {
            for (j in 0 until 16) {
                if (MathUtils.randomBoolean(0.4f)) {
                    pixmapTop.setColor(grassGreen.r * 0.8f, grassGreen.g * 0.8f, grassGreen.b * 0.8f, 1f)
                    pixmapTop.drawPixel(i, j)
                }
            }
        }

        // ۲. تکسچر کنار بلاک (خاک با نوار سبز بالاش)
        pixmapSide.setColor(dirtBrown)
        pixmapSide.fill()
        for (i in 0 until 16) {
            for (j in 0 until 16) {
                // ۴ ردیف بالا سبز باشه (چمن)
                if (j < 5) {
                    pixmapSide.setColor(grassGreen)
                } else {
                    pixmapSide.setColor(dirtBrown)
                }
                // نویز برای طبیعی تر شدن
                if (MathUtils.randomBoolean(0.3f)) {
                    pixmapSide.setColor(pixmapSide.color.r * 0.8f, pixmapSide.color.g * 0.8f, pixmapSide.color.b * 0.8f, 1f)
                }
                pixmapSide.drawPixel(i, j)
            }
        }

        // ۳. تکسچر پایین بلاک (خاک)
        pixmapBottom.setColor(dirtBrown)
        pixmapBottom.fill()
        for (i in 0 until 16) {
            for (j in 0 until 16) {
                if (MathUtils.randomBoolean(0.3f)) {
                    pixmapBottom.setColor(dirtBrown.r * 0.8f, dirtBrown.g * 0.8f, dirtBrown.b * 0.8f, 1f)
                    pixmapBottom.drawPixel(i, j)
                }
            }
        }

        return Triple(Texture(pixmapTop), Texture(pixmapSide), Texture(pixmapBottom))
    }

    private fun createBlocksAndTextures() {
        val (texTop, texSide, texBottom) = createTextures()
        val modelBuilder = ModelBuilder()

        // ساخت مدل سفارشی (چون مدل‌های عادی فقط یک تکسچر دارن، ما از متریال‌های جداگانه استفاده می‌کنیم)
        // برای سادگی در این نسخه، کل بلاک‌های چمن رو با تکسچر بغل (که هم خاک داره هم چمن) می‌سازیم.
        // اینطوری از هر طرف نگاه کنی قشنگه.
        grassBlockModel = modelBuilder.createBox(1f, 1f, 1f, 
            Material(TextureAttribute.createDiffuse(texSide)), 
            (Usage.Position or Usage.Normal or Usage.TextureCoordinates).toLong()
        )
        
        dirtBlockModel = modelBuilder.createBox(1f, 1f, 1f, 
            Material(TextureAttribute.createDiffuse(texBottom)), 
            (Usage.Position or Usage.Normal or Usage.TextureCoordinates).toLong()
        )
    }

    private fun addBlock(x: Int, y: Int, z: Int, isGrass: Boolean) {
        val key = "$x,$y,$z"
        if (blocks.containsKey(key)) return

        val model = if (isGrass) grassBlockModel else dirtBlockModel
        val instance = ModelInstance(model)
        instance.transform.setToTranslation(x.toFloat(), y.toFloat(), z.toFloat())
        blocks[key] = instance
        blocksList.add(instance)
    }

    private fun generateWorld() {
        for (x in -20..20) {
            for (z in -20..20) {
                val height = (sin(x.toFloat() / 3f) * 3 + sin(z.toFloat() / 3f) * 3).toInt()
                
                // بلاک رویی (چمن)
                addBlock(x, height, z, true)
                // بلاک‌های زیرین (خاک)
                for (y in height - 1 downTo 0) {
                    addBlock(x, y, z, false)
                }
            }
        }
    }

    private fun setupControls() {
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                val y = Gdx.graphics.height - screenY // معکوس کردن محور Y

                // چک کردن دکمه‌های D-Pad (سمت چپ)
                if (screenX < Gdx.graphics.width / 2) {
                    if (checkButton(screenX, y, dpadMargin, dpadMargin + btnSize * 1.5f)) btnUp = true
                    else if (checkButton(screenX, y, dpadMargin, dpadMargin - btnSize * 0.5f)) btnDown = true
                    else if (checkButton(screenX, y, dpadMargin - btnSize, dpadMargin + btnSize * 0.5f)) btnLeft = true
                    else if (checkButton(screenX, y, dpadMargin + btnSize, dpadMargin + btnSize * 0.5f)) btnRight = true
                } 
                // چک کردن دکمه‌های عملیات (سمت راست)
                else {
                    if (checkButton(screenX, y, Gdx.graphics.width - actionMargin - btnSize, actionMargin + btnSize * 2f)) {
                        btnJumpPressed = true
                    } else if (checkButton(screenX, y, Gdx.graphics.width - actionMargin - btnSize, actionMargin + btnSize * 0.8f)) {
                        btnBreakPressed = true
                    } else if (checkButton(screenX, y, Gdx.graphics.width - actionMargin - btnSize * 2.2f, actionMargin + btnSize * 0.8f)) {
                        btnPlacePressed = true
                    } else {
                        // اگر جای دیگه‌ای از سمت راست لمس شد، دوربین بچرخه
                        if (touchRightId == -1) touchRightId = pointer
                    }
                }
                return true
            }

            override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
                if (pointer == touchRightId) {
                    val deltaX = Gdx.input.getDeltaX(pointer)
                    val deltaY = Gdx.input.getDeltaY(pointer)
                    cam.rotate(Vector3.Y, -deltaX * cameraSpeed)
                    val rightVector = Vector3(cam.direction).crs(Vector3.Y).nor()
                    cam.rotate(rightVector, -deltaY * cameraSpeed)
                    cam.update()
                }
                return true
            }

            override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                btnUp = false; btnDown = false; btnLeft = false; btnRight = false
                btnJumpPressed = false; btnBreakPressed = false; btnPlacePressed = false
                if (pointer == touchRightId) touchRightId = -1
                return true
            }
        }
    }

    private fun checkButton(tx: Int, ty: Int, bx: Float, by: Float): Boolean {
        return tx >= bx && tx <= bx + btnSize && ty >= by && ty <= by + btnSize
    }

    override fun render() {
        val delta = Gdx.graphics.deltaTime

        // فیزیک: جاذبه
        velocity.y += gravity * delta

        // پرش
        if (btnJumpPressed && isGrounded) {
            velocity.y = jumpForce
            isGrounded = false
        }

        // حرکت افقی
        val forward = Vector3(cam.direction.x, 0f, cam.direction.z).nor()
        val right = Vector3(cam.direction).crs(Vector3.Y).nor()
        val moveVec = Vector3()

        if (btnUp) moveVec.add(forward)
        if (btnDown) moveVec.sub(forward)
        if (btnLeft) moveVec.sub(right)
        if (btnRight) moveVec.add(right)

        if (moveVec.len() > 0) {
            moveVec.nor().scl(moveSpeed)
            velocity.x = moveVec.x
            velocity.z = moveVec.z
        } else {
            velocity.x = 0f
            velocity.z = 0f
        }

        cam.position.add(velocity.x * delta, velocity.y * delta, velocity.z * delta)

        // تشخیص برخورد (Collision) با زمین
        val px = MathUtils.round(cam.position.x)
        val pz = MathUtils.round(cam.position.z)
        var highestY = -100f

        // پیدا کردن ارتفاع بلوک زیر پای بازیکن
        for (y in 0..30) {
            if (blocks.containsKey("$px,$y,$pz")) {
                highestY = y.toFloat()
            }
        }

        if (cam.position.y < highestY + playerHeight) {
            cam.position.y = highestY + playerHeight
            velocity.y = 0f
            isGrounded = true
        } else {
            isGrounded = false
        }

        // عملیات کندن (Break)
        if (btnBreakPressed) {
            val ray = cam.getPickRay(Gdx.graphics.width / 2f, Gdx.graphics.height / 2f)
            val closestBlock = getClosestBlock(ray)
            if (closestBlock != null) {
                val pos = closestBlock.transform.getTranslation(Vector3())
                val key = "${MathUtils.round(pos.x)},${MathUtils.round(pos.y)},${MathUtils.round(pos.z)}"
                blocks.remove(key)
                blocksList.remove(closestBlock)
            }
            btnBreakPressed = false
        }

        // عملیات گذاشتن (Place)
        if (btnPlacePressed) {
            val ray = cam.getPickRay(Gdx.graphics.width / 2f, Gdx.graphics.height / 2f)
            val closestBlock = getClosestBlock(ray)
            if (closestBlock != null) {
                // پیدا کردن بلاک مجاور برای گذاشتن بلاک جدید
                val pos = closestBlock.transform.getTranslation(Vector3())
                // برای سادگی، بلاک رو یه واحد بالاتر از بلاک هدف می‌ذاریم (البته در نسخه‌های بعدی دقیق‌تر میشه)
                val nx = MathUtils.round(pos.x).toInt()
                val ny = MathUtils.round(pos.y).toInt() + 1
                val nz = MathUtils.round(pos.z).toInt()
                addBlock(nx, ny, nz, true)
            }
            btnPlacePressed = false
        }

        // رسم گرافیک
        Gdx.gl.glViewport(0, 0, Gdx.graphics.width, Gdx.graphics.height)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        Gdx.gl.glClearColor(0.5f, 0.7f, 1f, 1f)

        modelBatch.begin(cam)
        for (instance in blocksList) {
            modelBatch.render(instance, environment)
        }
        modelBatch.end()

        drawUI()
    }

    // پیدا کردن بلاکی که بازیکن بهش نگاه می‌کنه
    private fun getClosestBlock(ray: Ray): ModelInstance? {
        var closestDist = Float.MAX_VALUE
        var closestBlock: ModelInstance? = null

        for (inst in blocksList) {
            val pos = inst.transform.getTranslation(Vector3())
            val box = BoundingBox(
                Vector3(pos.x - 0.5f, pos.y - 0.5f, pos.z - 0.5f),
                Vector3(pos.x + 0.5f, pos.y + 0.5f, pos.z + 0.5f)
            )
            val intersection = Vector3()
            if (Intersector.intersectRayBoundsFast(ray, box)) {
                val dist = ray.origin.dst(pos)
                if (dist < closestDist) {
                    closestDist = dist
                    closestBlock = inst
                }
            }
        }
        return closestBlock
    }

    private fun drawUI() {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        // ** دکمه‌های D-Pad (چپ) **
        shapeRenderer.color = Color(1f, 1f, 1f, 0.3f) // نیمه شفاف
        // بالا
        shapeRenderer.rect(dpadMargin, dpadMargin + btnSize * 1.5f, btnSize, btnSize)
        // پایین
        shapeRenderer.rect(dpadMargin, dpadMargin - btnSize * 0.5f, btnSize, btnSize)
        // چپ
        shapeRenderer.rect(dpadMargin - btnSize, dpadMargin + btnSize * 0.5f, btnSize, btnSize)
        // راست
        shapeRenderer.rect(dpadMargin + btnSize, dpadMargin + btnSize * 0.5f, btnSize, btnSize)
        // مرکز
        shapeRenderer.rect(dpadMargin, dpadMargin + btnSize * 0.5f, btnSize, btnSize)

        // ** دکمه‌های عملیات (راست) **
        // پرش (بزرگ)
        shapeRenderer.color = Color(0.2f, 0.8f, 0.2f, 0.6f)
        shapeRenderer.rect(Gdx.graphics.width - actionMargin - btnSize, actionMargin + btnSize * 2f, btnSize, btnSize)
        
        // کندن (قرمز)
        shapeRenderer.color = Color(0.8f, 0.2f, 0.2f, 0.6f)
        shapeRenderer.rect(Gdx.graphics.width - actionMargin - btnSize, actionMargin + btnSize * 0.8f, btnSize, btnSize)

        // گذاشتن (آبی)
        shapeRenderer.color = Color(0.2f, 0.2f, 0.8f, 0.6f)
        shapeRenderer.rect(Gdx.graphics.width - actionMargin - btnSize * 2.2f, actionMargin + btnSize * 0.8f, btnSize, btnSize)

        // ** اینونتوری (پایین وسط) **
        val invSlotSize = 80f
        val invWidth = invSlotSize * 9
        val invX = (Gdx.graphics.width - invWidth) / 2f
        shapeRenderer.color = Color(0f, 0f, 0f, 0.5f)
        shapeRenderer.rect(invX - 10f, 20f, invWidth + 20f, invSlotSize + 20f)
        
        shapeRenderer.color = Color(0.5f, 0.5f, 0.5f, 0.8f)
        for (i in 0..8) {
            shapeRenderer.rect(invX + i * invSlotSize + 5f, 30f, invSlotSize - 10f, invSlotSize - 10f)
        }

        // ** کراس‌هیر (وسط) **
        shapeRenderer.color = Color.WHITE
        shapeRenderer.rect(Gdx.graphics.width / 2f - 2f, Gdx.graphics.height / 2f - 15f, 4f, 30f)
        shapeRenderer.rect(Gdx.graphics.width / 2f - 15f, Gdx.graphics.height / 2f - 2f, 30f, 4f)

        shapeRenderer.end()

        // ** نوشتن متن روی دکمه‌ها و مختصات **
        spriteBatch.begin()
        font.draw(spriteBatch, "X: ${cam.position.x.toInt()} Y: ${cam.position.y.toInt()} Z: ${cam.position.z.toInt()}", 20f, Gdx.graphics.height - 20f)
        
        // نوشتن علامت روی D-Pad
        font.draw(spriteBatch, "^", dpadMargin + btnSize / 2f - 10f, dpadMargin + btnSize * 2.5f - 10f)
        font.draw(spriteBatch, "v", dpadMargin + btnSize / 2f - 10f, dpadMargin + btnSize * 0.5f - 10f)
        font.draw(spriteBatch, "<", dpadMargin - btnSize / 2f - 10f, dpadMargin + btnSize * 1.5f - 10f)
        font.draw(spriteBatch, ">", dpadMargin + btnSize * 1.5f - 10f, dpadMargin + btnSize * 1.5f - 10f)

        // نوشتن روی دکمه‌های عملیات
        font.draw(spriteBatch, "JUMP", Gdx.graphics.width - actionMargin - btnSize + 15f, actionMargin + btnSize * 2.5f - 10f)
        font.draw(spriteBatch, "BREAK", Gdx.graphics.width - actionMargin - btnSize + 10f, actionMargin + btnSize * 1.5f - 10f)
        font.draw(spriteBatch, "PLACE", Gdx.graphics.width - actionMargin - btnSize * 2.2f + 10f, actionMargin + btnSize * 1.5f - 10f)
        
        spriteBatch.end()
    }

    override fun dispose() {
        modelBatch.dispose()
        shapeRenderer.dispose()
        spriteBatch.dispose()
        font.dispose()
        grassBlockModel.dispose()
        dirtBlockModel.dispose()
    }
}
