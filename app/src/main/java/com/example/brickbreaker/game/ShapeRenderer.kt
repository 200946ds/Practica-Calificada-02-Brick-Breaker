
package com.example.brickbreaker.game

import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

class ShapeRenderer {

    private var program = 0

    private var positionHandle = 0
    private var colorHandle = 0
    private var matrixHandle = 0

    // Vertex Shader
    private val vertexShaderCode = """
        attribute vec4 aPosition;

        uniform mat4 uMatrix;

        void main() {
            gl_Position = uMatrix * aPosition;
        }
    """.trimIndent()

    // Fragment Shader
    private val fragmentShaderCode = """
        precision mediump float;

        uniform vec4 uColor;

        void main() {
            gl_FragColor = uColor;
        }
    """.trimIndent()

    // Inicializar el programa OpenGL
    fun initialize() {

        val vertexShader = loadShader(
            GLES20.GL_VERTEX_SHADER,
            vertexShaderCode
        )

        val fragmentShader = loadShader(
            GLES20.GL_FRAGMENT_SHADER,
            fragmentShaderCode
        )

        program = GLES20.glCreateProgram()

        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)

        GLES20.glLinkProgram(program)

        val status = IntArray(1)

        GLES20.glGetProgramiv(
            program,
            GLES20.GL_LINK_STATUS,
            status,
            0
        )

        if (status[0] == 0) {
            val error = GLES20.glGetProgramInfoLog(program)
            GLES20.glDeleteProgram(program)
            program = 0
            throw IllegalStateException("Error enlazando shaders: $error")
        }

        // Obtener ubicaciones de variables
        positionHandle = GLES20.glGetAttribLocation(
            program,
            "aPosition"
        )

        colorHandle = GLES20.glGetUniformLocation(
            program,
            "uColor"
        )

        matrixHandle = GLES20.glGetUniformLocation(
            program,
            "uMatrix"
        )
    }

    // Compilar un shader
    private fun loadShader(type: Int, code: String): Int {

        val shader = GLES20.glCreateShader(type)

        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)

        val status = IntArray(1)

        GLES20.glGetShaderiv(
            shader,
            GLES20.GL_COMPILE_STATUS,
            status,
            0
        )

        if (status[0] == 0) {
            val error = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw IllegalStateException("Error compilando shader: $error")
        }

        return shader
    }

    // Convertir coordenadas a FloatBuffer
    private fun createBuffer(vertices: FloatArray): FloatBuffer {

        val buffer = ByteBuffer
            .allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()

        buffer.put(vertices)
        buffer.position(0)

        return buffer
    }

    // Preparar el programa y los parámetros comunes
    private fun prepareDraw(
        color: FloatArray,
        matrix: FloatArray
    ) {

        GLES20.glUseProgram(program)

        GLES20.glUniform4fv(
            colorHandle,
            1,
            color,
            0
        )

        GLES20.glUniformMatrix4fv(
            matrixHandle,
            1,
            false,
            matrix,
            0
        )
    }

    // Dibujar un rectángulo
    fun drawRect(
        left: Float,
        bottom: Float,
        right: Float,
        top: Float,
        color: FloatArray,
        matrix: FloatArray
    ) {

        val vertices = floatArrayOf(
            left, bottom,
            right, bottom,
            left, top,
            right, top
        )

        val buffer = createBuffer(vertices)

        prepareDraw(color, matrix)

        GLES20.glEnableVertexAttribArray(positionHandle)

        GLES20.glVertexAttribPointer(
            positionHandle,
            2,
            GLES20.GL_FLOAT,
            false,
            0,
            buffer
        )

        GLES20.glDrawArrays(
            GLES20.GL_TRIANGLE_STRIP,
            0,
            4
        )

        GLES20.glDisableVertexAttribArray(positionHandle)
    }

    // Dibujar un círculo
    fun drawCircle(
        centerX: Float,
        centerY: Float,
        radius: Float,
        color: FloatArray,
        matrix: FloatArray,
        segments: Int = 40
    ) {

        val vertices = FloatArray((segments + 2) * 2)

        // Centro del círculo
        vertices[0] = centerX
        vertices[1] = centerY

        // Puntos de la circunferencia
        for (i in 0..segments) {

            val angle = 2.0 * Math.PI * i / segments

            val index = (i + 1) * 2

            vertices[index] =
                centerX + radius * cos(angle).toFloat()

            vertices[index + 1] =
                centerY + radius * sin(angle).toFloat()
        }

        val buffer = createBuffer(vertices)

        prepareDraw(color, matrix)

        GLES20.glEnableVertexAttribArray(positionHandle)

        GLES20.glVertexAttribPointer(
            positionHandle,
            2,
            GLES20.GL_FLOAT,
            false,
            0,
            buffer
        )

        GLES20.glDrawArrays(
            GLES20.GL_TRIANGLE_FAN,
            0,
            segments + 2
        )

        GLES20.glDisableVertexAttribArray(positionHandle)
    }
}
