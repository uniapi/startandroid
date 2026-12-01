/* \uFDFD
 *                           \u0648\u0671\u0630\u0643\u0631 \u0631\u0628\u0651\u0643
 *              \u0643\u062A\u0628\u0647 \u0639\u0628\u062F \u0671\u0644\u0643\u0631\u064A\u0645
 *  \u06F1\u06F4\u06F4\u06F8 \u062C\u0645\u0627\u062F\u0649 \u0627\u0644\u0622\u062E\u0631\u0629 \u06F2\u06F1
 */
package localhost.idroid.salamun

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20.GL_LINEAR
import android.opengl.GLES20.GL_TEXTURE0
import android.opengl.GLES20.GL_TEXTURE_2D
import android.opengl.GLES20.GL_TEXTURE_MAG_FILTER
import android.opengl.GLES20.GL_TEXTURE_MIN_FILTER
import android.opengl.GLES20.glActiveTexture
import android.opengl.GLES20.glBindTexture
import android.opengl.GLES20.glDeleteTextures
import android.opengl.GLES20.glGenTextures
import android.opengl.GLES20.glTexParameteri
import android.opengl.GLUtils

object TextureUtils {
	fun loadTexture(context: Context, resourceId: Int): Int {
		// Creating Texture Object
		val textureIds = IntArray(1)
		glGenTextures(1, textureIds, 0)
		if (textureIds[0] == 0) return 0
		// Getting Bitmap
		val options = BitmapFactory.Options().apply {
			inScaled = false
		}
		val bitmap = BitmapFactory.decodeResource(context.resources, resourceId, options)
		if (bitmap == null) {
			glDeleteTextures(1, textureIds, 0)
			return 0
		}
		// Setting Texture Object
		glActiveTexture(GL_TEXTURE0)
		glBindTexture(GL_TEXTURE_2D, textureIds[0])
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR)
		glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
		GLUtils.texImage2D(GL_TEXTURE_2D, 0, bitmap, 0)
		bitmap.recycle()
		// Resetting Target
		glBindTexture(GL_TEXTURE_2D, 0)
		return textureIds[0]
	}
}
