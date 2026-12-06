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
    
    // لیستی از بلوک‌هایی که قراره رسم بشن (دنیای ما)
    val instances = mutableListOf<ModelInstance>()

    override fun create() {
        modelBatch = ModelBatch()
        
        // تنظیمات نور خورشید
        environment = Environment().apply {
            set(ColorAttribute(ColorAttribute.AmbientLight, 0.6f, 0.6f, 0.6f, 1f))
            add(DirectionalLight().set(Color.WHITE, -1f, -0.8f, -0.2f))
        }

        // دوربین: ارتفاع ۴، کمی عقب‌تر
        cam = PerspectiveCamera(67f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        cam.position.set(0f, 4f, 0f) 
        cam.lookAt(10f, 4f, 0f) // به سمت جلو نگاه کن
        cam.near = 0.1f
        cam.far = 300f
        cam.update()

        // ساخت مدل یک مکعب (اندازه ۲x۲x۲)
        val modelBuilder = ModelBuilder()
        blockModel = modelBuilder.createBox(
            2f, 2f, 2f,
            Material(ColorAttribute.createDiffuse(Color(0xFF4CAF50.toInt()))), // رنگ سبز چمنی
            (Usage.Position or Usage.Normal).toLong()
        )

        // ساخت زمین ۱۰ در ۱۰ از مکعب‌ها با استفاده از کد (Procedural Generation)
        for (x in 0 until 10) {
            for (z in 0 until 10) {
                val instance = ModelInstance(blockModel)
                // مکعب‌ها رو کنار هم می‌چینیم
                instance.transform.setToTranslation(x * 2f, 0f, z * 2f)
                instances.add(instance)
            }
        }

        // مدیریت لمس صفحه برای چرخوندن دوربین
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

                // چرخش دوربین به چپ و راست (محور Y)
                cam.rotateAround(Vector3(0f, 1f, 0f), Vector3(0f, 1f, 0f), -deltaX * 0.3f)
                // چرخش دوربین به بالا و پایین (محور X دوربین)
                cam.rotate(cam.direction.crs(Vector3.Y), deltaY * 0.3f)
                
                cam.update()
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

        // رسم تمام مکعب‌های زمین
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
