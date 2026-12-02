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
import android.opengl.GLES20.GL_TEXTURE0
import android.opengl.GLES20.GL_TEXTURE_2D
import android.opengl.GLES20.GL_TEXTURE_CUBE_MAP
import android.opengl.GLES20.GL_TRIANGLES
import android.opengl.GLES20.GL_TRIANGLE_STRIP
import android.opengl.GLES20.GL_UNSIGNED_BYTE
import android.opengl.GLES20.glActiveTexture
import android.opengl.GLES20.glBindTexture
import android.opengl.GLES20.glClear
import android.opengl.GLES20.glClearColor
import android.opengl.GLES20.glDrawArrays
import android.opengl.GLES20.glDrawElements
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
	}
	private var programId = 0
	private lateinit var vertexData: FloatBuffer
	private lateinit var indexArray: ByteBuffer
	private var aPositionLocation = 0
	private var uTextureUnitLocation = 0
	private var uMatrixLocation = 0
	private val mProjectionMatrix = FloatArray(16)
	private val mViewMatrix = FloatArray(16)
	private val mModelMatrix = FloatArray(16)
	private val mMatrix = FloatArray(16)
	private var texture: Int = 0

	override fun onSurfaceCreated(arg0: GL10?, arg1: EGLConfig?) {
		glClearColor(0f, 0f, 0f, 1f)
		glEnable(GL_DEPTH_TEST)
		createAndUseProgram()
		getLocations()
		prepareData()
		bindData()
		createViewMatrix()
		Matrix.setIdentityM(mModelMatrix, 0)
	}
	override fun onSurfaceChanged(arg0: GL10?, width: Int, height: Int) {
		glViewport(0, 0, width, height)
		createProjectionMatrix(width, height)
		bindMatrix()
	}
	private fun prepareData() {
		val vertices = floatArrayOf(
			-1f, 1f, 1f,	// top left near
			 1f, 1f, 1f,	// top right near
			-1f,-1f, 1f,	// bottom left near
			 1f,-1f, 1f,	// bottom right near
			-1f, 1f,-1f,	// top left far
			 1f, 1f,-1f,	// top right far
			-1f,-1f,-1f,	// bottom left far
			 1f,-1f,-1f 	// bottom right far
		)
		vertexData = ByteBuffer
			.allocateDirect(vertices.size * 4)
			.order(ByteOrder.nativeOrder())
			.asFloatBuffer()
			.apply {
				put(vertices)
			}
		indexArray = ByteBuffer
			.allocateDirect(36)
			.apply {
				put(
					byteArrayOf(
						// nearest
						1, 3, 0,
						0, 3, 2,
						// farest
						4, 6, 5,
						5, 6, 7,
						// left
						0, 2, 4,
						4, 2, 6,
						// right
						5, 7, 1,
						1, 7, 3,
						// top
						5, 1, 4,
						4, 1, 0,
						// bottom
						6, 2, 7,
						7, 2, 3
					)
				)
			}
		indexArray.position(0)
		texture = TextureUtils.loadTextureCube(context, intArrayOf(R.drawable.box0, R.drawable.box1,
															R.drawable.box2, R.drawable.box3,
															R.drawable.box4, R.drawable.box5))
	}
	private fun createAndUseProgram() {
		val vertexShaderId = ShaderUtils.createShader(context, GL_VERTEX_SHADER, R.raw.vertex_shader)
		val fragmentShaderId = ShaderUtils.createShader(context, GL_FRAGMENT_SHADER, R.raw.fragment_shader)
		programId = ShaderUtils.createProgram(vertexShaderId, fragmentShaderId)
		glUseProgram(programId)
	}
	private fun getLocations() {
		aPositionLocation = glGetAttribLocation(programId, "a_Position")
		uTextureUnitLocation = glGetUniformLocation(programId, "u_TextureUnit")
		uMatrixLocation = glGetUniformLocation(programId, "u_Matrix")
	}
	private fun bindData() {
		// Vertices Coordinates
		vertexData.position(0)
		glVertexAttribPointer(aPositionLocation, POSITION_COUNT, GL_FLOAT, false, 0, vertexData)
		glEnableVertexAttribArray(aPositionLocation)
		// Placing Texture into TARGET CUBE_MAP of Unit 0
		glActiveTexture(GL_TEXTURE0)
		glBindTexture(GL_TEXTURE_CUBE_MAP, texture)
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
		val eyeY = 2f
		val eyeZ = 4f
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
		val mTempMatrix = FloatArray(16)
		Matrix.multiplyMM(mTempMatrix, 0, mViewMatrix, 0, mModelMatrix, 0)
		Matrix.multiplyMM(mMatrix, 0, mProjectionMatrix, 0, mTempMatrix, 0)
		glUniformMatrix4fv(uMatrixLocation, 1, false, mMatrix, 0)
	}
	override fun onDrawFrame(arg0: GL10?) {
		glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
		Matrix.setIdentityM(mModelMatrix, 0)
		setModelMatrix()
		glDrawElements(GL_TRIANGLES, 36, GL_UNSIGNED_BYTE, indexArray)
	}
	private fun setModelMatrix() {
		val angle = (SystemClock.uptimeMillis() % TIME).toFloat() / TIME * 360
		Matrix.rotateM(mModelMatrix, 0, angle, 0f, 1f, 0f)
		bindMatrix()
	}
}
