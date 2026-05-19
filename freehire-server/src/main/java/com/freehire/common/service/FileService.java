package com.freehire.common.service;

import com.freehire.common.exception.BusinessException;
import com.freehire.common.response.ResultCode;
import com.freehire.common.storage.FileStorageProperties;
import com.freehire.common.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * 文件服务（门面类）
 * 委托给 FileStorageService 实现
 *
 * @author FreeHire
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    private static final Pattern SAFE_FOLDER_PATTERN =
            Pattern.compile("^[A-Za-z0-9][A-Za-z0-9_-]*(/[A-Za-z0-9][A-Za-z0-9_-]*)*$");

    private final FileStorageService fileStorageService;
    private final FileStorageProperties fileStorageProperties;

    /**
     * 上传文件
     *
     * @param file   文件
     * @param folder 文件夹（如 resume、avatar）
     * @return 文件路径
     */
    public String uploadFile(MultipartFile file, String folder) {
        String safeFolder = validateUploadFile(file, folder);
        return fileStorageService.upload(file, safeFolder);
    }

    /**
     * 获取文件访问URL
     *
     * @param path 文件路径
     * @return 访问URL
     */
    public String getFileUrl(String path) {
        return fileStorageService.getUrl(path);
    }

    /**
     * 获取文件流
     *
     * @param path 文件路径
     * @return 文件流
     */
    public InputStream getFileStream(String path) {
        return fileStorageService.download(path);
    }

    /**
     * 删除文件
     *
     * @param path 文件路径
     */
    public void deleteFile(String path) {
        fileStorageService.delete(path);
    }

    /**
     * 判断文件是否存在
     *
     * @param path 文件路径
     * @return 是否存在
     */
    public boolean exists(String path) {
        return fileStorageService.exists(path);
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        String cleanFilename = filename.trim();
        int extensionIndex = cleanFilename.lastIndexOf(".");
        if (extensionIndex < 0 || extensionIndex == cleanFilename.length() - 1) {
            return "";
        }
        return cleanFilename.substring(extensionIndex + 1).toLowerCase();
    }

    /**
     * 验证文件类型
     */
    public boolean validateFileType(String filename, String... allowedTypes) {
        if (allowedTypes == null || allowedTypes.length == 0) {
            return true;
        }

        String extension = getFileExtension(filename);
        for (String type : allowedTypes) {
            if (type.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取当前存储类型
     */
    public String getStorageType() {
        return fileStorageService.getStorageType();
    }

    private String validateUploadFile(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.FILE_UPLOAD_ERROR, "上传文件不能为空");
        }

        String originalFilename = file.getOriginalFilename();
        if (!StringUtils.hasText(originalFilename)) {
            throw new BusinessException(ResultCode.FILE_UPLOAD_ERROR, "文件名不能为空");
        }

        String[] allowedTypes = getAllowedTypes();
        if (!validateFileType(originalFilename, allowedTypes)) {
            throw new BusinessException(ResultCode.FILE_TYPE_ERROR.getCode(),
                    "不支持的文件类型，请上传 " + String.join("/", allowedTypes) + " 格式的文件");
        }

        long maxFileSize = (long) fileStorageProperties.getLocal().getMaxFileSize() * 1024 * 1024;
        if (maxFileSize > 0 && file.getSize() > maxFileSize) {
            throw new BusinessException(ResultCode.FILE_UPLOAD_ERROR.getCode(),
                    "文件大小不能超过 " + fileStorageProperties.getLocal().getMaxFileSize() + "MB");
        }

        return normalizeFolder(folder);
    }

    private String normalizeFolder(String folder) {
        if (!StringUtils.hasText(folder)) {
            throw new BusinessException(ResultCode.FILE_UPLOAD_ERROR, "文件夹不能为空");
        }

        if (folder.indexOf('\\') >= 0) {
            throw new BusinessException(ResultCode.FILE_UPLOAD_ERROR, "非法文件夹路径");
        }

        String normalizedFolder = folder.trim();
        if (!SAFE_FOLDER_PATTERN.matcher(normalizedFolder).matches()) {
            throw new BusinessException(ResultCode.FILE_UPLOAD_ERROR, "非法文件夹路径");
        }

        return normalizedFolder;
    }

    private String[] getAllowedTypes() {
        String allowedTypes = fileStorageProperties.getLocal().getAllowedTypes();
        if (!StringUtils.hasText(allowedTypes)) {
            return new String[0];
        }
        return Arrays.stream(allowedTypes.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toArray(String[]::new);
    }
}
