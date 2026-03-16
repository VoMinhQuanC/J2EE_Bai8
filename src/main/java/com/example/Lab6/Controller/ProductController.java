package com.example.Lab6.Controller;

import com.example.Lab6.Model.Category;
import com.example.Lab6.Model.Product;
import com.example.Lab6.Service.CategoryService;
import com.example.Lab6.Service.ProductService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile; // Thư viện xử lý file

import java.nio.file.Files; // Các thư viện xử lý thư mục và copy file
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID; // Thư viện tạo chuỗi ngẫu nhiên chống trùng tên file

@Controller
@RequestMapping("/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;


    // Khi người dùng vào trang chủ "/", tự động chuyển hướng sang "/products"
    @GetMapping("/")
    public String home() {
        return "redirect:/products";
    }

    @GetMapping
    public String listProducts(Model model) {
        List<Product> productList = productService.getAllProducts();
        model.addAttribute("products", productList);

        // Lấy thông tin xác thực hiện tại
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // Kiểm tra xem người dùng có Role ADMIN không
        boolean isAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        // Gửi biến isAdmin sang giao diện
        model.addAttribute("isAdmin", isAdmin);

        return "product/list";
    }

    // ==========================================
    // TÍNH NĂNG MỚI: THÊM SẢN PHẨM CÓ UPLOAD ẢNH
    // ==========================================

    // 1. Hiển thị form Create
    @GetMapping("/create")
    public String showCreateForm(Model model) {
        model.addAttribute("product", new Product());
        model.addAttribute("categories", categoryService.getAllCategories());
        return "product/create"; // Gọi ra file create.html
    }

    // 2. Xử lý lưu dữ liệu và file ảnh khi bấm Submit
    @PostMapping("/create")
    public String createProduct(@Valid @ModelAttribute("product") Product product,
                                BindingResult result,
                                @RequestParam("imageProduct") MultipartFile imageProduct,
                                Model model) {
        // Kiểm tra lỗi validate (trống tên, giá...)
        if (result.hasErrors()) {
            model.addAttribute("categories", categoryService.getAllCategories());
            return "product/create";
        }

        // Xử lý upload file ảnh
        if (imageProduct != null && !imageProduct.isEmpty()) {
            try {
                // Đường dẫn lưu file: src/main/resources/static/images
                Path uploadDir = Paths.get("src/main/resources/static/images");
                if (!Files.exists(uploadDir)) {
                    Files.createDirectories(uploadDir);
                }

                // Thêm chuỗi ngẫu nhiên (UUID) vào trước tên file để không bị trùng lặp
                String fileName = UUID.randomUUID().toString() + "_" + imageProduct.getOriginalFilename();
                Path filePath = uploadDir.resolve(fileName);

                // Copy file từ form web vào thư mục project
                Files.copy(imageProduct.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

                // Lưu đường dẫn ảnh vào database
                product.setImage("/images/" + fileName);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // Lưu sản phẩm vào database
        productService.saveProduct(product);
        return "redirect:/products";
    }

    // ==========================================
    // CÁC CHỨC NĂNG CŨ (Sửa, Xóa...) GIỮ NGUYÊN
    // ==========================================

    @GetMapping("/add")
    public String showAddForm(Model model) {
        model.addAttribute("product", new Product());
        model.addAttribute("categories", categoryService.getAllCategories());
        return "product/add";
    }

    @PostMapping("/save")
    public String saveProduct(@Valid @ModelAttribute("product") Product product, BindingResult result, Model model) {
        if (result.hasErrors()) {
            model.addAttribute("categories", categoryService.getAllCategories());
            return "product/add";
        }
        productService.saveProduct(product);
        return "redirect:/products";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable("id") Integer id, Model model) {
        Product product = productService.getProductById(id);
        if (product != null) {
            model.addAttribute("product", product);
            model.addAttribute("categories", categoryService.getAllCategories());
            return "product/edit";
        }
        return "redirect:/products";
    }

    @PostMapping("/edit/{id}")
    public String updateProduct(@PathVariable("id") Integer id, @Valid @ModelAttribute("product") Product product, BindingResult result, Model model) {
        if (result.hasErrors()) {
            model.addAttribute("categories", categoryService.getAllCategories());
            return "product/edit";
        }
        product.setId(id);
        productService.saveProduct(product);
        return "redirect:/products";
    }

    @GetMapping("/delete/{id}")
    public String deleteProduct(@PathVariable("id") int id) {
        productService.deleteProduct(id);
        return "redirect:/products";
    }
}