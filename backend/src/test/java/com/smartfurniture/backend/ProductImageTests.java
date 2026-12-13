package com.smartfurniture.backend;

import com.smartfurniture.backend.controller.ProductImageController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProductImageTests {
    @Test
    void uploadAndRead(@TempDir Path dir) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new ProductImageController(dir)).build();
        for (String format : new String[]{"png", "jpeg"}) {
            var bytes = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), format, bytes);
            var file = new MockMultipartFile("file", "photo." + format, "image/" + format, bytes.toByteArray());
            var result = mvc.perform(multipart("/api/v1/products/images").file(file))
                    .andExpect(status().isOk()).andReturn();
            var url = new tools.jackson.databind.ObjectMapper().readTree(result.getResponse().getContentAsString())
                    .get("url").asString();
            assertTrue(url.startsWith("http://localhost/api/v1/product-images/"));
            mvc.perform(get(java.net.URI.create(url)))
                    .andExpect(status().isOk()).andExpect(content().contentType("image/" + format));
        }
    }

    @Test
    void invalidFile(@TempDir Path dir) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new ProductImageController(dir)).build();
        mvc.perform(multipart("/api/v1/products/images")
                .file(new MockMultipartFile("file", "chair.png", "image/png", new byte[12])))
                .andExpect(status().isBadRequest());
    }
}
