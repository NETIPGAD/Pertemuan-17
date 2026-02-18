package com.example.myfriend

import android.Manifest
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.room.Room
import coil.load
import com.example.myfriend.databinding.FragmentEditFriendBinding
import kotlinx.coroutines.launch
import java.io.File

class EditFriendFragment : Fragment() {
    private var _binding: FragmentEditFriendBinding? = null
    private val binding get() = _binding!!
    private val args: EditFriendFragmentArgs by navArgs()
    private val viewModel: EditFriendViewModel by viewModels()
    private var photoUri: Uri? = null

    private val requestPermissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        if (permissions.all { it.value }) {
            showPhotoSourceDialog()
        } else {
            AlertDialog.Builder(requireContext())
                .setTitle("Izin Ditolak")
                .setMessage("Aplikasi memerlukan izin kamera dan penyimpanan untuk mengambil atau memilih foto.")
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            photoUri = it
            binding.ivPhoto.load(it) {
                placeholder(R.drawable.placeholder)
                error(R.drawable.placeholder)
            }
            viewModel.updatePhotoUri(it.toString())
        }
    }

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && photoUri != null) {
            binding.ivPhoto.load(photoUri) {
                placeholder(R.drawable.placeholder)
                error(R.drawable.placeholder)
            }
            viewModel.updatePhotoUri(photoUri.toString())
        }
    }



    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEditFriendBinding.inflate(inflater, container, false)
        setHasOptionsMenu(true)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.loadFriend(args.friendId)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.friend.collect { friend ->
                    friend?.let {
                        binding.etName.setText(it.name)
                        binding.etSchool.setText(it.school)
                        binding.etBio.setText(it.bio)
                        val uri = it.photoUri?.let { uriStr ->
                            try {
                                Uri.parse(uriStr)
                            } catch (e: Exception) {
                                null
                            }
                        }
                        binding.ivPhoto.load(uri) {
                            placeholder(R.drawable.placeholder)
                            error(R.drawable.placeholder)
                        }
                        photoUri = uri
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.navigationEvent.collect {
                    findNavController().popBackStack()
                }
            }
        }

        binding.btnPhoto.setOnClickListener {
            checkPermissionsAndShowDialog()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_add_friiend, menu)
        super.onCreateOptionsMenu(menu, inflater)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_save -> {
                val name = binding.etName.text.toString()
                val school = binding.etSchool.text.toString()
                val bio = binding.etBio.text.toString()
                if (name.isNotBlank() && school.isNotBlank()) {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Konfirmasi")
                        .setMessage("Simpan perubahan?")
                        .setPositiveButton("Ya") { _, _ ->
                            viewModel.saveFriend(
                                args.friendId,
                                name,
                                school,
                                bio
                            )
                        }
                        .setNegativeButton("Tidak", null)
                        .show()
                } else {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Input Tidak Valid")
                        .setMessage("Nama dan sekolah harus diisi.")
                        .setPositiveButton("OK", null)
                        .show()
                }
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun checkPermissionsAndShowDialog() {
        val permissions = arrayOf(Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE)
        val allGranted = permissions.all {
            ContextCompat.checkSelfPermission(requireContext(), it) == PackageManager.PERMISSION_GRANTED
        }
        if (allGranted) {
            showPhotoSourceDialog()
        } else {
            requestPermissions.launch(permissions)
        }
    }

    private fun showPhotoSourceDialog() {
        val items = mutableListOf("Galeri")
        val cameraIntent = android.content.Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
        if (cameraIntent.resolveActivity(requireContext().packageManager) != null) {
            items.add(0, "Kamera")
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Pilih Sumber Foto")
            .setItems(items.toTypedArray()) { _, which ->
                when (items[which]) {
                    "Kamera" -> {
                        photoUri = createImageUri()
                        photoUri?.let { takePicture.launch(it) } ?: run {
                            AlertDialog.Builder(requireContext())
                                .setTitle("Kesalahan")
                                .setMessage("Gagal membuat URI untuk foto.")
                                .setPositiveButton("OK", null)
                                .show()
                        }
                    }
                    "Galeri" -> {
                        pickImage.launch("image/*")
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun createImageUri(): Uri? {
        return try {
            val image = File(requireContext().getExternalFilesDir("Pictures"), "friend_${System.currentTimeMillis()}.jpg")
            FileProvider.getUriForFile(requireContext(), "com.example.myfriend.fileprovider", image)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}