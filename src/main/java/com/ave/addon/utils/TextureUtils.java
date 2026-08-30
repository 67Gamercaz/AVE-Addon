package com.ave.addon.utils;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

public class TextureUtils {

    /**
     * Memuat file gambar dari folder eksternal .minecraft dan meregister sebagai Identifier
     */
    public static Identifier loadExternalTexture(String textureName, File imageFile) {
        if (!imageFile.exists()) return null;

        try (InputStream is = new FileInputStream(imageFile)) {
            NativeImage nativeImage = NativeImage.read(is);
            // FIX MINECRAFT 1.21.11: Tambahkan Supplier<String> di parameter pertama
            NativeImageBackedTexture texture = new NativeImageBackedTexture(() -> "AVE_Dynamic_" + textureName, nativeImage);

            Identifier id = Identifier.of("ave-addon", "dynamic/" + textureName.toLowerCase());
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
            return id;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
