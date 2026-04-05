package com.example.library.ai;

import com.example.library.model.CryptoKey;
import com.example.library.model.Student;
import com.example.library.model.StudentProfile;
import com.example.library.servie.ICryptoKeyService;
import com.example.library.utils.CryptoUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.List;

@Service
public class StudentPdfService {
    private final ICryptoKeyService cryptoKeyService;
    private final CryptoUtils cryptoUtils;

    public StudentPdfService(ICryptoKeyService cryptoKeyService, CryptoUtils cryptoUtils) {
        this.cryptoKeyService = cryptoKeyService;
        this.cryptoUtils = cryptoUtils;
    }

    public byte[] buildStudentPdf(Student student, StudentProfile profile) throws Exception {
        String decryptedMarks = tryDecryptMarks(profile);

        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                float margin = 48f;
                float y = page.getMediaBox().getHeight() - margin;

                cs.beginText();
                cs.setFont(PDType1Font.HELVETICA_BOLD, 16);
                cs.newLineAtOffset(margin, y);
                cs.showText("Campus Connect - Student Details");
                cs.endText();

                y -= 28;

                y = writeLine(cs, margin, y, "Student ID (DB): " + safe(student.getId()));
                y = writeLine(cs, margin, y, "Name: " + safe(student.getName()));
                y = writeLine(cs, margin, y, "Email: " + safe(student.getEmail()));
                y = writeLine(cs, margin, y, "Phone: " + safe(String.valueOf(student.getPhoneNumber())));

                if (profile != null) {
                    y -= 10;
                    y = writeLine(cs, margin, y, "Profile Status: " + safe(profile.getStatus()));
                    y = writeLine(cs, margin, y, "Branch: " + safe(profile.getBranch()));
                    y = writeLine(cs, margin, y, "DOB: " + safe(profile.getDoB()));
                    y = writeLine(cs, margin, y, "Qualification: " + safe(profile.getQualification()));
                    y = writeLine(cs, margin, y, "Marks: " + safe(decryptedMarks));
                    y = writeLine(cs, margin, y, "Resume File: " + safe(profile.getResume()));
                } else {
                    y -= 10;
                    y = writeLine(cs, margin, y, "Profile: Not found");
                }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }

    private String tryDecryptMarks(StudentProfile profile) {
        if (profile == null || profile.getStudentId() == null || profile.getMarks() == null) return "N/A";
        try {
            List<CryptoKey> cryptoKeys = cryptoKeyService.findByUserIdAndAlgorithm(profile.getStudentId(), "RSA");
            if (cryptoKeys == null || cryptoKeys.isEmpty()) return "N/A";
            CryptoKey cryptoKey = cryptoKeys.get(0);

            PrivateKey privateKey = KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(cryptoKey.getPrivateKey())));
            return cryptoUtils.decryptRSA(profile.getMarks(), privateKey);
        } catch (Exception e) {
            return "N/A";
        }
    }

    private float writeLine(PDPageContentStream cs, float x, float y, String text) throws Exception {
        cs.beginText();
        cs.setFont(PDType1Font.HELVETICA, 12);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
        return y - 16;
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }
}

