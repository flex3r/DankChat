package com.flxrs.dankchat.ui.share

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.flxrs.dankchat.data.repo.data.DataRepository
import com.flxrs.dankchat.di.DispatchersProvider
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ShareUploadViewModelTest {
    private val application: Application = ApplicationProvider.getApplicationContext()
    private val dispatcher = UnconfinedTestDispatcher()
    private val dispatchersProvider: DispatchersProvider = mockk { every { io } returns dispatcher }
    private val dataRepository: DataRepository = mockk()
    private val uri = Uri.parse("content://example/image")

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `failed and successful uploads leave no copies behind`() {
        val uploaded = mutableListOf<String>()
        coEvery { dataRepository.uploadMedia(any()) } answers {
            uploaded += firstArg<File>().readText()
            Result.failure(IOException())
        } andThenAnswer {
            uploaded += firstArg<File>().readText()
            Result.success("https://example.com/image")
        }
        shadowOf(application.contentResolver).registerInputStreamSupplier(uri) { "image".byteInputStream() }

        val viewModel = ShareUploadViewModel(application, dataRepository, dispatchersProvider, SavedStateHandle(mapOf(Intent.EXTRA_STREAM to uri)))
        viewModel.upload()

        assertEquals(expected = ShareUploadState.Success("https://example.com/image"), actual = viewModel.state.value)
        assertEquals(expected = listOf("image", "image"), actual = uploaded)
        assertEquals(expected = 0, actual = mediaFileCount())
    }

    @Test
    fun `failed copies are deleted`() {
        shadowOf(application.contentResolver).registerInputStreamSupplier(uri) { throw IOException() }

        ShareUploadViewModel(application, dataRepository, dispatchersProvider, SavedStateHandle(mapOf(Intent.EXTRA_STREAM to uri)))

        assertEquals(expected = 0, actual = mediaFileCount())
    }

    private fun mediaFileCount(): Int = application
        .getExternalFilesDir("Media")
        ?.listFiles()
        .orEmpty()
        .size
}
