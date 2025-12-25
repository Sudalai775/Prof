package com.professor.attendance.utils;

import android.graphics.Bitmap;
import android.os.Environment;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class SignatureUtils {

    public static String saveSignature(Bitmap bitmap) {
        File signatureDir = new File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                "Signatures"
        );

        if (!signatureDir.exists()) {
            signatureDir.mkdirs();
        }

        String filename = "signature_" + System.currentTimeMillis() + ".png";
        File signatureFile = new File(signatureDir, filename);

        try (FileOutputStream fos = new FileOutputStream(signatureFile)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
            return signatureFile.getAbsolutePath();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static boolean deleteSignature(String filePath) {
        File file = new File(filePath);
        return file.exists() && file.delete();
    }
}
