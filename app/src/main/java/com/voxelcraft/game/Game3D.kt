package com.voxelcraft.game

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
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
import com.badlogic.gdx.math.MathUtils

class Game3D : ApplicationAdapter() {
    lateinit var modelBatch: ModelBatch
    lateinit var environment: Environment
    lateinit var cam: PerspectiveCamera
    lateinit var model: Model
    lateinit var instance: ModelInstance

    override fun create() {
        modelBatch = ModelBatch()
        
        // تنظیمات محیط و نور
        environment = Environment().apply {
            set(ColorAttribute(ColorAttribute.AmbientLight, 0.4f, 0.4f, 0.4f, 1f))
            add(DirectionalLight().set(Color.WHITE, -1f, -0.8f, -0.2f))
        }

        // تنظیمات دوربین سه‌بعدی
        cam = PerspectiveCamera(67f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        cam.position.set(10f, 10f, 10f)
        cam.lookAt(0f, 0f, 0f)
        cam.near = 1f
        cam.far = 300f
        cam.update()

        // ساخت یک مکعب سه‌بعدی با کد (مثل ماینکرفت)
        val modelBuilder = ModelBuilder()
        model = modelBuilder.createBox(
            4f, 4f, 4f, // طول، عرض، ارتفاع
            Material(ColorAttribute.createDiffuse(Color.GREEN)),
            Usage.Position or Usage.Normal
        )
        instance = ModelInstance(model)
    }

    override fun render() {
        // پاک کردن صفحه با رنگ آبی آسمانی
        Gdx.gl.glViewport(0, 0, Gdx.graphics.width, Gdx.graphics.height)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        Gdx.gl.glClearColor(0.5f, 0.7f, 1f, 1f)

        // چرخش مکعب در فضا
        val delta = Gdx.graphics.deltaTime
        instance.transform.rotate(0f, 1f, 0f, 45f * delta)
        instance.transform.rotate(1f, 0f, 0f, 20f * delta)

        // رسم مکعب
        modelBatch.begin(cam)
        modelBatch.render(instance, environment)
        modelBatch.end()
    }

    override fun dispose() {
        modelBatch.dispose()
        model.dispose()
    }
}
