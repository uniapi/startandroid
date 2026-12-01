/* \uFDFD
 *                           \u0648\u0671\u0630\u0643\u0631 \u0631\u0628\u0651\u0643
 *              \u0643\u062A\u0628\u0647 \u0639\u0628\u062F \u0671\u0644\u0643\u0631\u064A\u0645
 *  \u06F1\u06F4\u06F4\u06F8 \u062C\u0645\u0627\u062F\u0649 \u0627\u0644\u0622\u062E\u0631\u0629 \u06F1\u06F8
 */
package localhost.idroid.salamun

import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

import android.opengl.GLES20.GL_COLOR_BUFFER_BIT
import android.opengl.GLES20.GL_DEPTH_BUFFER_BIT
import android.opengl.GLES20.GL_DEPTH_TEST
import android.opengl.GLES20.GL_FLOAT
import android.opengl.GLES20.GL_VERTEX_SHADER
import android.opengl.GLES20.GL_FRAGMENT_SHADER
import android.opengl.GLES20.GL_TRIANGLES
import android.opengl.GLES20.GL_TEXTURE0
import android.opengl.GLES20.GL_TEXTURE_2D
import android.opengl.GLES20.GL_TRIANGLE_STRIP
import android.opengl.GLES20.glActiveTexture
import android.opengl.GLES20.glBindTexture
import android.opengl.GLES20.glClear
import android.opengl.GLES20.glClearColor
import android.opengl.GLES20.glDrawArrays
import android.opengl.GLES20.glEnable
import android.opengl.GLES20.glEnableVertexAttribArray
import android.opengl.GLES20.glGetAttribLocation
import android.opengl.GLES20.glGetUniformLocation
import android.opengl.GLES20.glUniform1i
import android.opengl.GLES20.glUniformMatrix4fv
import android.opengl.GLES20.glUseProgram
import android.opengl.GLES20.glVertexAttribPointer
import android.opengl.GLES20.glViewport
import android.opengl.Matrix
import android.opengl.GLSurfaceView.Renderer
import android.content.Context
import android.os.SystemClock

class OpenGLRenderer(private val context: Context) : Renderer {
	companion object {
		private val TIME: Long = 10000
		private val POSITION_COUNT = 3
		private val TEXTURE_COUNT = 2
		private val STRIDE = (POSITION_COUNT + TEXTURE_COUNT) * 4
	}
	private var programId = 0
	private lateinit var vertexData: FloatBuffer
	private var aPositionLocation = 0
	private var aTextureLocation = 0
	private var uTextureUnitLocation = 0
	private var uMatrixLocation = 0
	private val mProjectionMatrix = FloatArray(16)
	private val mViewMatrix = FloatArray(16)
	private val mMatrix = FloatArray(16)
	private var texture: Int = 0
	private var texture2: Int = 0

	override fun onSurfaceCreated(arg0: GL10?, arg1: EGLConfig?) {
		glClearColor(0f, 0f, 0f, 1f)
		glEnable(GL_DEPTH_TEST)
		createAndUseProgram()
		getLocations()
		prepareData()
		bindData()
		createViewMatrix()
	}
	override fun onSurfaceChanged(arg0: GL10?, width: Int, height: Int) {
		glViewport(0, 0, width, height)
		createProjectionMatrix(width, height)
		bindMatrix()
	}
	private fun prepareData() {
		val vertices = floatArrayOf(
			-1f, 1f, 1f,	0f, 0f,
			-1f,-1f, 1f,	0f, 1f,
			 1f, 1f, 1f,	1f, 0f,
			 1f,-1f, 1f,	1f, 1f,

			-1f, 4f, 1f,	0f, 0f,
			-1f, 2f, 1f,	0f, 1f,
			 1f, 4f, 1f,	0.5f, 0f,
			 1f, 2f, 1f,	0.5f, 1f
		)
		vertexData = ByteBuffer
			.allocateDirect(vertices.size * 4)
			.order(ByteOrder.nativeOrder())
			.asFloatBuffer()
			.apply {
				put(vertices)
			}
		texture = TextureUtils.loadTexture(context, R.drawable.box)
		texture2 = TextureUtils.loadTexture(context, R.drawable.boxes)
	}
	private fun createAndUseProgram() {
		val vertexShaderId = ShaderUtils.createShader(context, GL_VERTEX_SHADER, R.raw.vertex_shader)
		val fragmentShaderId = ShaderUtils.createShader(context, GL_FRAGMENT_SHADER, R.raw.fragment_shader)
		programId = ShaderUtils.createProgram(vertexShaderId, fragmentShaderId)
		glUseProgram(programId)
	}
	private fun getLocations() {
		aPositionLocation = glGetAttribLocation(programId, "a_Position")
		aTextureLocation = glGetAttribLocation(programId, "a_Texture")
		uTextureUnitLocation = glGetUniformLocation(programId, "u_TextureUnit")
		uMatrixLocation = glGetUniformLocation(programId, "u_Matrix")
	}
	private fun bindData() {
		// Vertices Coordinates
		vertexData.position(0)
		glVertexAttribPointer(aPositionLocation, POSITION_COUNT, GL_FLOAT, false, STRIDE, vertexData)
		glEnableVertexAttribArray(aPositionLocation)
		// Texture Coordinates
		vertexData.position(POSITION_COUNT)
		glVertexAttribPointer(aTextureLocation, TEXTURE_COUNT, GL_FLOAT, false, STRIDE, vertexData)
		glEnableVertexAttribArray(aTextureLocation)
		// Placing Texture into Target 2D Unit 0
		glActiveTexture(GL_TEXTURE0)
		glBindTexture(GL_TEXTURE_2D, texture)
		// Texture Unit
		glUniform1i(uTextureUnitLocation, 0)
	}
	private fun createProjectionMatrix(width: Int, height: Int) {
		var ratio = 1.0f
		var left = -1.0f
		var right = 1.0f
		var bottom = -1.0f
		var top = 1.0f
		val near = 2.0f
		val far = 12.0f
		if (width > height) {
			ratio = width.toFloat() / height
			left *= ratio
			right *= ratio
		} else {
			ratio = height.toFloat() / width
			bottom *= ratio
			top *= ratio
		}
		Matrix.frustumM(mProjectionMatrix, 0, left, right, bottom, top, near, far)
	}
	private fun createViewMatrix() {
		// Camera Position Point
		val eyeX = 0f
		val eyeY = 0f
		val eyeZ = 7f
		// Camera Direction Point
		val centerX = 0f
		val centerY = 0f
		val centerZ = 0f
		// Up Vector
		val upX = 0f
		val upY = 1f
		val upZ = 0f
		Matrix.setLookAtM(mViewMatrix, 0, eyeX, eyeY, eyeZ, centerX, centerY, centerZ, upX, upY, upZ)
	}
	private fun bindMatrix() {
		Matrix.multiplyMM(mMatrix, 0, mProjectionMatrix, 0, mViewMatrix, 0)
		glUniformMatrix4fv(uMatrixLocation, 1, false, mMatrix, 0)
	}
	override fun onDrawFrame(arg0: GL10?) {
		glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
		glBindTexture(GL_TEXTURE_2D, texture)
		glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)
		glBindTexture(GL_TEXTURE_2D, texture2)
		glDrawArrays(GL_TRIANGLE_STRIP, 4, 4)
	}
}
