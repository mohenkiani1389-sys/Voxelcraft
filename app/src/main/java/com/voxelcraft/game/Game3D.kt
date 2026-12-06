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
    lateinit var stoneBlockModel: Model

    // نوع بلاک انتخاب شده (0=چمن, 1=خاک, 2=سنگ)
    var selectedBlockIndex = 0
    
    // اینونتوری (تعداد بلاک‌ها)
    val inventoryCounts = intArrayOf(10, 10, 10) // با ۱۰ تا از هر کدوم شروع می‌کنیم
    val maxStackSize = 64

    // فیزیک بازیکن
    var velocity = Vector3(0f, 0f, 0f)
    var isGrounded = false
    val gravity = -30f
    val jumpForce = 12f
    val moveSpeed = 6f
    val playerHeight = 1.6f

    // سیستم زمان شکستن بلاک (Mining Time)
    var breakProgress = 0f
    val timeToBreak = 1.2f // ۱.۲ ثانیه طول می‌کشه تا بلاک بشکنه
    var isBreaking = false

    // کنترل‌ها
    var btnUp = false
    var btnDown = false
    var btnLeft = false
    var btnRight = false
    var btnJumpPressed = false
    var btnBreakHeld = false // دکمه کندن باید نگه داشته بشه
    var btnPlacePressed = false

    val btnSize = 120f
    val dpadMargin = 50f
    val actionMargin = 50f
    var touchRightId = -1
    val cameraSpeed = 0.2f

    // فاصله دید (Culling)
    val renderDistance = 60f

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

    private fun createTextures(): Triple<Texture, Texture, Texture> {
        val pixmapTop = Pixmap(16, 16, Pixmap.Format.RGBA8888)
        val pixmapSide = Pixmap(16, 16, Pixmap.Format.RGBA8888)
        val pixmapBottom = Pixmap(16, 16, Pixmap.Format.RGBA8888)

        val grassGreen = Color(0.4f, 0.8f, 0.2f, 1f)
        val dirtBrown = Color(0.5f, 0.3f, 0.15f, 1f)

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

        pixmapSide.setColor(dirtBrown)
        pixmapSide.fill()
        for (i in 0 until 16) {
            for (j in 0 until 16) {
                val baseColor = if (j < 5) grassGreen else dirtBrown
                if (MathUtils.randomBoolean(0.3f)) {
                    pixmapSide.setColor(baseColor.r * 0.8f, baseColor.g * 0.8f, baseColor.b * 0.8f, 1f)
                } else {
                    pixmapSide.setColor(baseColor)
                }
                pixmapSide.drawPixel(i, j)
            }
        }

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

    private fun createStoneTexture(): Texture {
        val pixmap = Pixmap(16, 16, Pixmap.Format.RGBA8888)
        val stoneGray = Color(0.5f, 0.5f, 0.5f, 1f)
        pixmap.setColor(stoneGray)
        pixmap.fill()
        for (i in 0 until 16) {
            for (j in 0 until 16) {
                if (MathUtils.randomBoolean(0.4f)) {
                    pixmap.setColor(stoneGray.r * 0.7f, stoneGray.g * 0.7f, stoneGray.b * 0.7f, 1f)
                    pixmap.drawPixel(i, j)
                }
            }
        }
        return Texture(pixmap)
    }

    private fun createBlocksAndTextures() {
        val (_, texSide, texBottom) = createTextures()
        val texStone = createStoneTexture()
        val modelBuilder = ModelBuilder()

        grassBlockModel = modelBuilder.createBox(1f, 1f, 1f, 
            Material(TextureAttribute.createDiffuse(texSide)), 
            (Usage.Position or Usage.Normal or Usage.TextureCoordinates).toLong()
        )
        
        dirtBlockModel = modelBuilder.createBox(1f, 1f, 1f, 
            Material(TextureAttribute.createDiffuse(texBottom)), 
            (Usage.Position or Usage.Normal or Usage.TextureCoordinates).toLong()
        )

        stoneBlockModel = modelBuilder.createBox(1f, 1f, 1f, 
            Material(TextureAttribute.createDiffuse(texStone)), 
            (Usage.Position or Usage.Normal or Usage.TextureCoordinates).toLong()
        )
    }

    private fun addBlock(x: Int, y: Int, z: Int, blockType: Int) {
        val key = "$x,$y,$z"
        if (blocks.containsKey(key)) return

        val model = when(blockType) {
            0 -> grassBlockModel
            1 -> dirtBlockModel
            2 -> stoneBlockModel
            else -> grassBlockModel
        }
        val instance = ModelInstance(model)
        instance.transform.setToTranslation(x.toFloat(), y.toFloat(), z.toFloat())
        blocks[key] = instance
        blocksList.add(instance)
    }

    private fun generateWorld() {
        for (x in -20..20) {
            for (z in -20..20) {
                val height = (sin(x.toFloat() / 3f) * 3f + sin(z.toFloat() / 3f) * 3f).toInt()
                addBlock(x, height, z, 0) // چمن
                for (y in height - 1 downTo 0) {
                    addBlock(x, y, z, 1) // خاک
                }
                if (height > 2) {
                    for (y in height - 2 downTo 0) {
                        addBlock(x, y, z, 2) // سنگ
                    }
                }
            }
        }
    }

    private fun setupControls() {
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                val y = (Gdx.graphics.height - screenY).toFloat()
                val x = screenX.toFloat()
                val sw = Gdx.graphics.width.toFloat()

                // کلیک روی اینونتوری
                val invSlotSize = 80f
                val invWidth = invSlotSize * 9f
                val invX = (sw - invWidth) / 2f
                
                if (y >= 20f && y <= 20f + invSlotSize) {
                    for (i in 0..8) {
                        val slotX = invX + i * invSlotSize + 5f
                        if (x >= slotX && x <= slotX + invSlotSize - 10f) {
                            if (i < 3) {
                                selectedBlockIndex = i
                                Gdx.input.vibrate(30)
                            }
                            return true
                        }
                    }
                }

                if (x < sw / 2f) {
                    if (checkButton(x, y, dpadMargin, dpadMargin + btnSize * 1.5f)) btnUp = true
                    else if (checkButton(x, y, dpadMargin, dpadMargin - btnSize * 0.5f)) btnDown = true
                    else if (checkButton(x, y, dpadMargin - btnSize, dpadMargin + btnSize * 0.5f)) btnLeft = true
                    else if (checkButton(x, y, dpadMargin + btnSize, dpadMargin + btnSize * 0.5f)) btnRight = true
                } else {
                    if (checkButton(x, y, sw - actionMargin - btnSize, actionMargin + btnSize * 2f)) {
                        btnJumpPressed = true
                    } else if (checkButton(x, y, sw - actionMargin - btnSize, actionMargin + btnSize * 0.8f)) {
                        btnBreakHeld = true
                        isBreaking = true
                        breakProgress = 0f
                    } else if (checkButton(x, y, sw - actionMargin - btnSize * 2.2f, actionMargin + btnSize * 0.8f)) {
                        btnPlacePressed = true
                    } else {
                        if (touchRightId == -1) touchRightId = pointer
                    }
                }
                return true
            }

            override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
                if (pointer == touchRightId) {
                    val deltaX = Gdx.input.getDeltaX(pointer).toFloat()
                    val deltaY = Gdx.input.getDeltaY(pointer).toFloat()
                    cam.rotate(Vector3.Y, -deltaX * cameraSpeed)
                    val rightVector = Vector3(cam.direction).crs(Vector3.Y).nor()
                    cam.rotate(rightVector, -deltaY * cameraSpeed)
                    cam.update()
                }
                return true
            }

            override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                btnUp = false; btnDown = false; btnLeft = false; btnRight = false
                btnJumpPressed = false; btnPlacePressed = false
                btnBreakHeld = false
                isBreaking = false
                breakProgress = 0f
                if (pointer == touchRightId) touchRightId = -1
                return true
            }
        }
    }

    private fun checkButton(tx: Float, ty: Float, bx: Float, by: Float): Boolean {
        return tx >= bx && tx <= bx + btnSize && ty >= by && ty <= by + btnSize
    }

    override fun render() {
        val delta = Gdx.graphics.deltaTime

        velocity.y += gravity * delta

        if (btnJumpPressed && isGrounded) {
            velocity.y = jumpForce
            isGrounded = false
        }

        val forward = Vector3(cam.direction.x, 0f, cam.direction.z).nor()
        val right = Vector3(cam.direction).crs(Vector3.Y).nor()
        val moveVec = Vector3()

        if (btnUp) moveVec.add(forward)
        if (btnDown) moveVec.sub(forward)
        if (btnLeft) moveVec.sub(right)
        if (btnRight) moveVec.add(right)

        if (moveVec.len() > 0f) {
            moveVec.nor().scl(moveSpeed)
            velocity.x = moveVec.x
            velocity.z = moveVec.z
        } else {
            velocity.x = 0f
            velocity.z = 0f
        }

        cam.position.add(velocity.x * delta, velocity.y * delta, velocity.z * delta)

        val px = MathUtils.round(cam.position.x)
        val pz = MathUtils.round(cam.position.z)
        var highestY = -100f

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

        // 🛠️ سیستم زمان شکستن بلاک (Mining Time)
        if (isBreaking) {
            breakProgress += delta / timeToBreak
            
            if (breakProgress >= 1f) {
                val ray = cam.getPickRay(Gdx.graphics.width.toFloat() / 2f, Gdx.graphics.height.toFloat() / 2f)
                val closestBlock = getClosestBlock(ray)
                if (closestBlock != null) {
                    val pos = closestBlock.transform.getTranslation(Vector3())
                    val key = "${MathUtils.round(pos.x)},${MathUtils.round(pos.y)},${MathUtils.round(pos.z)}"
                    blocks.remove(key)
                    blocksList.remove(closestBlock)
                    
                    // باگ: تشخیص نوع بلاک برای اضافه کردن به اینونتوری
                    // فعلاً برای سادگی فرض می‌کنیم همون بلاکی که انتخاب کردیم رو کندیم
                    if (inventoryCounts[selectedBlockIndex] < maxStackSize) {
                        inventoryCounts[selectedBlockIndex]++
                    }
                    
                    Gdx.input.vibrate(50)
                }
                isBreaking = false
                breakProgress = 0f
            }
        }

        // 📦 گذاشتن بلاک با چک کردن اینونتوری
        if (btnPlacePressed) {
            val ray = cam.getPickRay(Gdx.graphics.width.toFloat() / 2f, Gdx.graphics.height.toFloat() / 2f)
            val closestBlock = getClosestBlock(ray)
            if (closestBlock != null) {
                if (inventoryCounts[selectedBlockIndex] > 0) {
                    val pos = closestBlock.transform.getTranslation(Vector3())
                    val nx = MathUtils.round(pos.x)
                    val ny = MathUtils.round(pos.y) + 1
                    val nz = MathUtils.round(pos.z)
                    
                    addBlock(nx, ny, nz, selectedBlockIndex)
                    inventoryCounts[selectedBlockIndex]-- // کم کردن از اینونتوری
                    Gdx.input.vibrate(50)
                } else {
                    // اگه بلاک نداشتیم، ویبره هشدار
                    Gdx.input.vibrate(200)
                }
            }
            btnPlacePressed = false
        }

        Gdx.gl.glViewport(0, 0, Gdx.graphics.width, Gdx.graphics.height)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        Gdx.gl.glClearColor(0.5f, 0.7f, 1f, 1f)

        // 🚀 بهینه‌سازی: فقط بلاک‌های نزدیک رو رسم کن
        modelBatch.begin(cam)
        for (instance in blocksList) {
            val pos = instance.transform.getTranslation(Vector3())
            if (cam.position.dst(pos) <= renderDistance) {
                modelBatch.render(instance, environment)
            }
        }
        modelBatch.end()

        drawUI()
    }

    private fun getClosestBlock(ray: Ray): ModelInstance? {
        var closestDist = Float.MAX_VALUE
        var closestBlock: ModelInstance? = null

        for (inst in blocksList) {
            val pos = inst.transform.getTranslation(Vector3())
            // بهینه‌سازی برای پیدا کردن بلاک
            if (ray.origin.dst(pos) > 10f) continue 

            val box = BoundingBox(
                Vector3(pos.x - 0.5f, pos.y - 0.5f, pos.z - 0.5f),
                Vector3(pos.x + 0.5f, pos.y + 0.5f, pos.z + 0.5f)
            )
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
        val sw = Gdx.graphics.width.toFloat()
        val sh = Gdx.graphics.height.toFloat()

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        // D-Pad
        shapeRenderer.color = Color(1f, 1f, 1f, 0.3f)
        shapeRenderer.rect(dpadMargin, dpadMargin + btnSize * 1.5f, btnSize, btnSize)
        shapeRenderer.rect(dpadMargin, dpadMargin - btnSize * 0.5f, btnSize, btnSize)
        shapeRenderer.rect(dpadMargin - btnSize, dpadMargin + btnSize * 0.5f, btnSize, btnSize)
        shapeRenderer.rect(dpadMargin + btnSize, dpadMargin + btnSize * 0.5f, btnSize, btnSize)
        shapeRenderer.rect(dpadMargin, dpadMargin + btnSize * 0.5f, btnSize, btnSize)

        // Action Buttons
        shapeRenderer.color = Color(0.2f, 0.8f, 0.2f, 0.6f)
        shapeRenderer.rect(sw - actionMargin - btnSize, actionMargin + btnSize * 2f, btnSize, btnSize)
        
        shapeRenderer.color = Color(0.8f, 0.2f, 0.2f, 0.6f)
        shapeRenderer.rect(sw - actionMargin - btnSize, actionMargin + btnSize * 0.8f, btnSize, btnSize)

        shapeRenderer.color = Color(0.2f, 0.2f, 0.8f, 0.6f)
        shapeRenderer.rect(sw - actionMargin - btnSize * 2.2f, actionMargin + btnSize * 0.8f, btnSize, btnSize)

        // نوار پیشرفت شکستن بلاک (زیر کراس‌هیر)
        if (isBreaking && breakProgress > 0f) {
            shapeRenderer.color = Color.BLACK
            shapeRenderer.rect(sw / 2f - 50f, sh / 2f - 40f, 100f, 10f)
            shapeRenderer.color = Color.YELLOW
            shapeRenderer.rect(sw / 2f - 50f, sh / 2f - 40f, 100f * breakProgress, 10f)
        }

        // Inventory
        val invSlotSize = 80f
        val invWidth = invSlotSize * 9f
        val invX = (sw - invWidth) / 2f
        shapeRenderer.color = Color(0f, 0f, 0f, 0.5f)
        shapeRenderer.rect(invX - 10f, 20f, invWidth + 20f, invSlotSize + 20f)
        
        for (i in 0..8) {
            if (i == selectedBlockIndex && i < 3) {
                shapeRenderer.color = Color.WHITE
            } else {
                shapeRenderer.color = Color(0.5f, 0.5f, 0.5f, 0.8f)
            }
            shapeRenderer.rect(invX + i * invSlotSize + 5f, 30f, invSlotSize - 10f, invSlotSize - 10f)
        }

        // Crosshair
        shapeRenderer.color = Color.WHITE
        shapeRenderer.rect(sw / 2f - 2f, sh / 2f - 15f, 4f, 30f)
        shapeRenderer.rect(sw / 2f - 15f, sh / 2f - 2f, 30f, 4f)

        shapeRenderer.end()

        spriteBatch.begin()
        font.draw(spriteBatch, "X: ${cam.position.x.toInt()} Y: ${cam.position.y.toInt()} Z: ${cam.position.z.toInt()}", 20f, sh - 20f)
        
        font.draw(spriteBatch, "^", dpadMargin + btnSize / 2f - 10f, dpadMargin + btnSize * 2.5f - 10f)
        font.draw(spriteBatch, "v", dpadMargin + btnSize / 2f - 10f, dpadMargin + btnSize * 0.5f - 10f)
        font.draw(spriteBatch, "<", dpadMargin - btnSize / 2f - 10f, dpadMargin + btnSize * 1.5f - 10f)
        font.draw(spriteBatch, ">", dpadMargin + btnSize * 1.5f - 10f, dpadMargin + btnSize * 1.5f - 10f)

        font.draw(spriteBatch, "JUMP", sw - actionMargin - btnSize + 15f, actionMargin + btnSize * 2.5f - 10f)
        font.draw(spriteBatch, "BREAK", sw - actionMargin - btnSize + 10f, actionMargin + btnSize * 1.5f - 10f)
        font.draw(spriteBatch, "PLACE", sw - actionMargin - btnSize * 2.2f + 10f, actionMargin + btnSize * 1.5f - 10f)
        
        // نمایش تعداد بلاک‌ها روی اینونتوری
        val invXStart = invX + 15f
        for (i in 0..2) {
            font.draw(spriteBatch, inventoryCounts[i].toString(), invXStart + i * invSlotSize, 70f)
        }
        
        spriteBatch.end()
    }

    override fun dispose() {
        modelBatch.dispose()
        shapeRenderer.dispose()
        spriteBatch.dispose()
        font.dispose()
        grassBlockModel.dispose()
        dirtBlockModel.dispose()
        stoneBlockModel.dispose()
    }
}
