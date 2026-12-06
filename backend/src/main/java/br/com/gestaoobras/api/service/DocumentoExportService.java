package br.com.gestaoobras.api.service;

import br.com.gestaoobras.api.domain.entity.DocumentoObra;
import br.com.gestaoobras.api.domain.enums.FormatoExportacaoDocumento;
import br.com.gestaoobras.api.exception.BusinessRuleException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class DocumentoExportService {

    public record ExportedFile(byte[] bytes, String contentType, String filename) {}

    public ExportedFile exportar(
            DocumentoObra doc,
            byte[] originalBytes,
            FormatoExportacaoDocumento formato
    ) {
        FormatoExportacaoDocumento target = formato != null ? formato : FormatoExportacaoDocumento.ORIGINAL;
        String baseName = stripExtension(doc.getNomeOriginal());
        String mime = doc.getMimeType() != null ? doc.getMimeType().toLowerCase(Locale.ROOT) : "";

        if (target == FormatoExportacaoDocumento.ORIGINAL) {
            return new ExportedFile(originalBytes, doc.getMimeType(), doc.getNomeOriginal());
        }

        try {
            if (target == FormatoExportacaoDocumento.PDF) {
                if (mime.contains("pdf")) {
                    return new ExportedFile(originalBytes, "application/pdf", baseName + ".pdf");
                }
                if (mime.startsWith("image/")) {
                    byte[] pdfBytes = imagemParaPdf(originalBytes, doc.getNomeOriginal());
                    return new ExportedFile(pdfBytes, "application/pdf", baseName + ".pdf");
                }
                byte[] pdfBytes = gerarResumoPdf(doc);
                return new ExportedFile(pdfBytes, "application/pdf", baseName + ".pdf");
            }

            // Formatos de imagem: JPG, JPEG, PNG
            String imageFormat = target == FormatoExportacaoDocumento.PNG ? "png" : "jpg";
            String ext = target == FormatoExportacaoDocumento.JPEG ? ".jpeg" : ("." + imageFormat);
            String outMime = target == FormatoExportacaoDocumento.PNG ? "image/png" : "image/jpeg";

            BufferedImage buffered;
            if (mime.contains("pdf")) {
                buffered = pdfParaImagem(originalBytes);
            } else if (mime.startsWith("image/")) {
                buffered = ImageIO.read(new ByteArrayInputStream(originalBytes));
                if (buffered == null) {
                    throw new BusinessRuleException("Não foi possível decodificar a imagem armazenada.");
                }
            } else {
                byte[] resumoPdf = gerarResumoPdf(doc);
                buffered = pdfParaImagem(resumoPdf);
            }

            byte[] outBytes = encodeImage(buffered, imageFormat);
            return new ExportedFile(outBytes, outMime, baseName + ext);
        } catch (IOException ex) {
            throw new BusinessRuleException("Erro ao converter documento para " + target + ": " + ex.getMessage());
        }
    }

    public byte[] criarPacoteZip(List<ExportedFile> arquivos) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos)) {
            int idx = 1;
            for (ExportedFile file : arquivos) {
                String entryName = String.format("%02d_%s", idx++, file.filename().replaceAll("[\\\\/]", "_"));
                zos.putNextEntry(new ZipEntry(entryName));
                zos.write(file.bytes());
                zos.closeEntry();
            }
            zos.finish();
            return baos.toByteArray();
        } catch (IOException ex) {
            throw new BusinessRuleException("Erro ao gerar pacote ZIP de documentos: " + ex.getMessage());
        }
    }

    private byte[] imagemParaPdf(byte[] imageBytes, String name) throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(imageBytes));
            if (img == null) {
                throw new BusinessRuleException("Arquivo de imagem inválido para conversão em PDF.");
            }
            byte[] jpegBytes = encodeImage(img, "jpg");
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDImageXObject pdImage = PDImageXObject.createFromByteArray(document, jpegBytes, name);
            float margin = 36f;
            float maxW = page.getMediaBox().getWidth() - (margin * 2);
            float maxH = page.getMediaBox().getHeight() - (margin * 2);
            float scale = Math.min(maxW / pdImage.getWidth(), maxH / pdImage.getHeight());
            float drawW = pdImage.getWidth() * scale;
            float drawH = pdImage.getHeight() * scale;
            float x = (page.getMediaBox().getWidth() - drawW) / 2f;
            float y = (page.getMediaBox().getHeight() - drawH) / 2f;

            try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                cs.drawImage(pdImage, x, y, drawW, drawH);
            }
            document.save(out);
            return out.toByteArray();
        }
    }

    private BufferedImage pdfParaImagem(byte[] pdfBytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFRenderer renderer = new PDFRenderer(document);
            return renderer.renderImageWithDPI(0, 150, ImageType.RGB);
        }
    }

    private byte[] gerarResumoPdf(DocumentoObra doc) throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            NumberFormat brl = NumberFormat.getCurrencyInstance(Locale.of("pt", "BR"));
            DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");

            try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                float y = 780f;
                cs.beginText();
                cs.setFont(fontBold, 16);
                cs.newLineAtOffset(48, y);
                cs.showText(sanitize("Gestao de Obras - Comprovante de Documento"));
                cs.endText();

                y -= 28;
                y = writeLine(cs, fontBold, 11, 48, y, "Obra: " + doc.getObra().getNome());
                y = writeLine(cs, fontRegular, 10, 48, y, "Tipo: " + doc.getTipoDocumento());
                y = writeLine(cs, fontRegular, 10, 48, y, "Arquivo original: " + doc.getNomeOriginal());
                if (doc.getNumeroDocumento() != null) {
                    y = writeLine(cs, fontRegular, 10, 48, y, "Numero do documento: " + doc.getNumeroDocumento());
                }
                if (doc.getChaveAcessoNfe() != null) {
                    y = writeLine(cs, fontRegular, 10, 48, y, "Chave NF-e: " + doc.getChaveAcessoNfe());
                }
                if (doc.getFornecedorNome() != null) {
                    y = writeLine(cs, fontRegular, 10, 48, y, "Fornecedor: " + doc.getFornecedorNome());
                }
                if (doc.getFornecedorCnpj() != null) {
                    y = writeLine(cs, fontRegular, 10, 48, y, "CNPJ: " + doc.getFornecedorCnpj());
                }
                if (doc.getValorExtraido() != null) {
                    y = writeLine(cs, fontBold, 12, 48, y - 6, "Valor Total: " + brl.format(doc.getValorExtraido()));
                }
                if (doc.getDataEmissao() != null) {
                    y = writeLine(cs, fontRegular, 10, 48, y, "Data de Emissao: " + doc.getDataEmissao().format(dateFmt));
                }
                if (doc.getLancamento() != null) {
                    writeLine(cs, fontRegular, 10, 48, y, "Vinculado ao Lancamento Financeiro ID #" + doc.getLancamento().getId());
                }
            }

            document.save(out);
            return out.toByteArray();
        }
    }

    private float writeLine(
            PDPageContentStream cs,
            PDType1Font font,
            float size,
            float x,
            float y,
            String text
    ) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(sanitize(text));
        cs.endText();
        return y - 18f;
    }

    private byte[] encodeImage(BufferedImage source, String format) throws IOException {
        BufferedImage toWrite = source;
        if ("jpg".equalsIgnoreCase(format) && source.getColorModel().hasAlpha()) {
            BufferedImage rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, source.getWidth(), source.getHeight());
            g.drawImage(source, 0, 0, null);
            g.dispose();
            toWrite = rgb;
        }
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(toWrite, format, baos);
            return baos.toByteArray();
        }
    }

    private String stripExtension(String filename) {
        if (filename == null || filename.isBlank()) {
            return "documento";
        }
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(0, dot) : filename;
    }

    private String sanitize(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace('\n', ' ')
                .replace('\r', ' ')
                .replaceAll("[^\\x20-\\x7E\\xA0-\\xFF]", "");
    }
}
