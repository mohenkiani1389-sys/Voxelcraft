package com.voxelcraft.game

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.graphics.VertexAttributes.Usage
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelBatch
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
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

    // برای HUD (متن و اینونتوری)
    lateinit var spriteBatch: SpriteBatch
    lateinit var font: BitmapFont
    lateinit var shapeRenderer: ShapeRenderer

    // کنترل‌ها
    var moveDirection = Vector2(0f, 0f)
    var touchLeftId = -1
    var touchRightId = -1
    var joystickOrigin = Vector2()
    val cameraSpeed = 0.2f
    val moveSpeed = 10f

    override fun create() {
        modelBatch = ModelBatch()
        spriteBatch = SpriteBatch()
        shapeRenderer = ShapeRenderer()
        font = BitmapFont()
        font.data.setScale(2f) // بزرگ کردن فونت

        environment = Environment().apply {
            set(ColorAttribute(ColorAttribute.AmbientLight, 0.7f, 0.7f, 0.7f, 1f))
            add(DirectionalLight().set(Color.WHITE, -1f, -0.8f, -0.2f))
        }

        cam = PerspectiveCamera(67f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        cam.position.set(0f, 15f, 0f) // بالاتر شروع می‌کنیم که زمین رو ببینیم
        cam.lookAt(10f, 15f, 10f)
        cam.near = 0.1f
        cam.far = 300f
        cam.update()

        generateWorld()

        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (screenX < Gdx.graphics.width / 2) {
                    if (touchLeftId == -1) {
                        touchLeftId = pointer
                        joystickOrigin.set(screenX.toFloat(), screenY.toFloat())
                    }
                } else {
                    if (touchRightId == -1) {
                        touchRightId = pointer
                    }
                }
                return true
            }

            override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
                if (pointer == touchLeftId) {
                    // حرکت (جوی‌استیک)
                    val dx = screenX - joystickOrigin.x
                    val dy = screenY - joystickOrigin.y
                    moveDirection.set(dx, dy).nor() // نرمال‌سازی
                } else if (pointer == touchRightId) {
                    // چرخش دوربین (رفع باگ معکوس بودن)
                    val deltaX = Gdx.input.getDeltaX(pointer)
                    val deltaY = Gdx.input.getDeltaY(pointer)

                    cam.rotate(Vector3.Y, -deltaX * cameraSpeed)
                    val rightVector = Vector3(cam.direction).crs(Vector3.Y).nor()
                    // علامت منفی قبل از deltaY مشکل برعکس بودن رو حل کرد
                    cam.rotate(rightVector, -deltaY * cameraSpeed) 
                    cam.update()
                }
                return true
            }

            override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                if (pointer == touchLeftId) {
                    touchLeftId = -1
                    moveDirection.set(0f, 0f)
                }
                if (pointer == touchRightId) {
                    touchRightId = -1
                }
                return true
            }
        }
    }

    private fun generateWorld() {
        val modelBuilder = ModelBuilder()
        
        // متریال‌ها
        val grassMat = Material(ColorAttribute.createDiffuse(Color(0.2f, 0.7f, 0.2f, 1f)))
        val dirtMat = Material(ColorAttribute.createDiffuse(Color(0.5f, 0.3f, 0.1f, 1f)))
        val woodMat = Material(ColorAttribute.createDiffuse(Color(0.4f, 0.2f, 0.1f, 1f)))
        val leafMat = Material(ColorAttribute.createDiffuse(Color(0.1f, 0.5f, 0.1f, 1f)))

        // مدل‌ها
        val grassModel = modelBuilder.createBox(2f, 2f, 2f, grassMat, (Usage.Position or Usage.Normal).toLong())
        val dirtModel = modelBuilder.createBox(2f, 2f, 2f, dirtMat, (Usage.Position or Usage.Normal).toLong())
        val woodModel = modelBuilder.createBox(2f, 2f, 2f, woodMat, (Usage.Position or Usage.Normal).toLong())
        val leafModel = modelBuilder.createBox(2f, 2f, 2f, leafMat, (Usage.Position or Usage.Normal).toLong())

        // ساخت دنیا (اندازه 30x30)
        for (x in -15..15) {
            for (z in -15..15) {
                // ساخت ارتفاع با استفاده از سینوس (شبیه تپه‌های ماینکرفت)
                val height = (sin(x.toFloat() / 3f) * 3 + sin(z.toFloat() / 3f) * 3).toInt()
                
                // بلاک چمن (بالاترین)
                val grass = ModelInstance(grassModel)
                grass.transform.setToTranslation(x * 2f, height * 2f, z * 2f)
                instances.add(grass)

                // بلاک خاک (زیر چمن تا عمق)
                for (y in height - 1 downTo 0) {
                    val dirt = ModelInstance(dirtModel)
                    dirt.transform.setToTranslation(x * 2f, y * 2f, z * 2f)
                    instances.add(dirt)
                }

                // تولید تصادفی درخت
                if (MathUtils.randomBoolean(0.05f) && height > 0) {
                    // تنه درخت
                    for (y in 1..3) {
                        val wood = ModelInstance(woodModel)
                        wood.transform.setToTranslation(x * 2f, (height + y) * 2f, z * 2f)
                        instances.add(wood)
                    }
                    // برگ‌های درخت
                    for (lx in -1..1) {
                        for (ly in 2..4) {
                            for (lz in -1..1) {
                                val leaf = ModelInstance(leafModel)
                                leaf.transform.setToTranslation((x + lx) * 2f, (height + ly) * 2f, (z + lz) * 2f)
                                instances.add(leaf)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun render() {
        // منطق حرکت بازیکن
        if (moveDirection.len() > 0.1f) {
            // حرکت به جلو و عقب (با نادیده گرفتن ارتفاع دوربین)
            val forward = Vector3(cam.direction.x, 0f, cam.direction.z).nor()
            val right = Vector3(cam.direction).crs(Vector3.Y).nor()
            
            // محاسبه جهت حرکت
            val velocity = Vector3()
            velocity.add(forward.scl(-moveDirection.y)) // y در تاچ معکوس است
            velocity.add(right.scl(moveDirection.x))
            velocity.nor().scl(moveSpeed * Gdx.graphics.deltaTime)

            cam.position.add(velocity)
            cam.update()
        }

        Gdx.gl.glViewport(0, 0, Gdx.graphics.width, Gdx.graphics.height)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        Gdx.gl.glClearColor(0.5f, 0.7f, 1f, 1f)

        modelBatch.begin(cam)
        for (instance in instances) {
            modelBatch.render(instance, environment)
        }
        modelBatch.end()

        // رسم HUD (مختصات و اینونتوری)
        drawHUD()
    }

    private fun drawHUD() {
        spriteBatch.begin()
        // نمایش مختصات (X, Y, Z)
        val coords = "X: ${cam.position.x.toInt()}  Y: ${cam.position.y.toInt()}  Z: ${cam.position.z.toInt()}"
        font.draw(spriteBatch, coords, 20f, Gdx.graphics.height - 20f)
        
        // نمایش راهنما
        font.draw(spriteBatch, "Left: Move | Right: Look", 20f, Gdx.graphics.height - 60f)
        spriteBatch.end()

        // رسم یک اینونتوری ساده در پایین صفحه
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        shapeRenderer.color = Color.BLACK
        shapeRenderer.rect(Gdx.graphics.width / 2f - 150f, 20f, 300f, 60f) // پس‌زمینه اینونتوری
        
        shapeRenderer.color = Color.DARK_GRAY
        for (i in 0..4) {
            shapeRenderer.rect(Gdx.graphics.width / 2f - 140f + (i * 60f), 30f, 50f, 40f) // 5 اسلات
        }
        shapeRenderer.end()
    }

    override fun dispose() {
        modelBatch.dispose()
        spriteBatch.dispose()
        shapeRenderer.dispose()
        font.dispose()
    }
}
