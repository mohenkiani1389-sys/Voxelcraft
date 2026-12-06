package com.voxelcraft.game

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.graphics.VertexAttributes.Usage
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelBatch
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.math.Vector3

class Game3D : ApplicationAdapter() {
    lateinit var modelBatch: ModelBatch
    lateinit var environment: Environment
    lateinit var cam: PerspectiveCamera
    lateinit var blockModel: Model
    val instances = mutableListOf<ModelInstance>()

    override fun create() {
        modelBatch = ModelBatch()
        
        // ۱. اصلاح نورپردازی (روشن‌تر و طبیعی‌تر)
        environment = Environment().apply {
            set(ColorAttribute(ColorAttribute.AmbientLight, 0.8f, 0.8f, 0.8f, 1f)) // نور محیطی
            add(DirectionalLight().set(Color.WHITE, -1f, -0.8f, -0.2f)) // نور خورشید
        }

        // ۲. دوربین اول شخص (FPS)
        cam = PerspectiveCamera(67f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        cam.position.set(0f, 3f, 0f) // ارتفاع ۳ متری از زمین
        cam.lookAt(10f, 3f, 0f) 
        cam.near = 0.1f
        cam.far = 300f
        cam.update()

        // ۳. اصلاح رنگ (استفاده از RGB به جای Hex تا صورتی نشه)
        val modelBuilder = ModelBuilder()
        blockModel = modelBuilder.createBox(
            2f, 2f, 2f,
            Material(ColorAttribute.createDiffuse(Color(0.2f, 0.7f, 0.2f, 1f))), // سبز چمنی استاندارد
            (Usage.Position or Usage.Normal).toLong()
        )

        // ۴. ساخت دنیای ماینکرفتی (با کوه و دره)
        for (x in -10..10) {
            for (z in -10..10) {
                val instance = ModelInstance(blockModel)
                // ساخت ارتفاع تصادفی (بعضی بلاک‌ها بالا، بعضی پایین)
                val height = when {
                    (x + z) % 4 == 0 -> 1f // تپه
                    (x - z) % 5 == 0 -> 0f // زمین صاف
                    else -> 0f
                }
                instance.transform.setToTranslation(x * 2f, height, z * 2f)
                instances.add(instance)
            }
        }

        // ۵. اصلاح منطق چرخش دوربین (حالت FPS واقعی بدون سوسو زدن)
        Gdx.input.inputProcessor = object : InputAdapter() {
            var lastX = 0f
            var lastY = 0f

            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
                lastX = screenX.toFloat()
                lastY = screenY.toFloat()
                return true
            }

            override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
                val deltaX = screenX - lastX
                val deltaY = screenY - lastY

                // چرخش به چپ و راست (محور Y)
                cam.rotate(Vector3.Y, -deltaX * 0.2f)
                
                // چرخش به بالا و پایین (محور X نسبت به دوربین)
                val rightVector = Vector3(cam.direction).crs(Vector3.Y).nor()
                cam.rotate(rightVector, deltaY * 0.2f)
                
                cam.update() // آپدیت اجباری دوربین برای جلوگیری از سوسو زدن
                
                lastX = screenX.toFloat()
                lastY = screenY.toFloat()
                return true
            }
        }
    }

    override fun render() {
        Gdx.gl.glViewport(0, 0, Gdx.graphics.width, Gdx.graphics.height)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        Gdx.gl.glClearColor(0.5f, 0.7f, 1f, 1f) // آسمان آبی

        modelBatch.begin(cam)
        for (instance in instances) {
            modelBatch.render(instance, environment)
        }
        modelBatch.end()
    }

    override fun dispose() {
        modelBatch.dispose()
        blockModel.dispose()
    }
}
