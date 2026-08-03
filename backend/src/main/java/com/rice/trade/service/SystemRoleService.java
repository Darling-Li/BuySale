package com.rice.trade.service;

import com.rice.trade.dto.SystemRoleRequest;
import com.rice.trade.dto.SystemRoleResponse;
import com.rice.trade.entity.SystemRole;
import com.rice.trade.exception.BusinessException;
import com.rice.trade.exception.ResourceNotFoundException;
import com.rice.trade.mapper.SystemRoleMapper;
import com.rice.trade.security.SystemRoles;
import java.util.List;
import java.util.Locale;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemRoleService {

    private final SystemRoleMapper systemRoleMapper;

    public SystemRoleService(SystemRoleMapper systemRoleMapper) {
        this.systemRoleMapper = systemRoleMapper;
    }

    @Transactional(readOnly = true)
    public List<SystemRoleResponse> list() {
        return systemRoleMapper.findAll().stream()
                .filter(role -> !SystemRoles.SUPER_ADMIN.equals(role.getCode()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SystemRole requireByCode(String code) {
        SystemRole role = systemRoleMapper.findByCode(normalizeCode(code));
        if (role == null) {
            throw new ResourceNotFoundException("角色不存在：" + code);
        }
        return role;
    }

    @Transactional
    public SystemRoleResponse create(SystemRoleRequest request) {
        requireCurrentSuperAdmin();
        String code = normalizeCode(request.code());
        if (SystemRoles.SUPER_ADMIN.equals(code)) {
            throw new BusinessException("超级管理员角色不能新增或编辑");
        }
        if (systemRoleMapper.findByCode(code) != null) {
            throw new BusinessException("角色编码已存在：" + code);
        }

        SystemRole role = new SystemRole();
        fill(role, request);
        systemRoleMapper.insert(role);
        return toResponse(systemRoleMapper.findById(role.getId()));
    }

    @Transactional
    public SystemRoleResponse update(Long id, SystemRoleRequest request) {
        requireCurrentSuperAdmin();
        SystemRole role = requireById(id);
        if (SystemRoles.SUPER_ADMIN.equals(role.getCode())) {
            throw new BusinessException("超级管理员角色不能编辑");
        }
        String code = normalizeCode(request.code());
        if (SystemRoles.SUPER_ADMIN.equals(code)) {
            throw new BusinessException("角色编码不能设置为超级管理员");
        }
        SystemRole existing = systemRoleMapper.findByCode(code);
        if (existing != null && !existing.getId().equals(id)) {
            throw new BusinessException("角色编码已存在：" + code);
        }

        fill(role, request);
        role.setId(id);
        systemRoleMapper.update(role);
        return toResponse(requireById(id));
    }

    @Transactional(readOnly = true)
    public SystemRole requireById(Long id) {
        SystemRole role = systemRoleMapper.findById(id);
        if (role == null) {
            throw new ResourceNotFoundException("角色不存在：" + id);
        }
        return role;
    }

    public SystemRoleResponse toResponse(SystemRole role) {
        return new SystemRoleResponse(
                role.getId(),
                role.getCode(),
                role.getName(),
                role.getDescription(),
                role.getEnabled(),
                role.getCreatedAt(),
                role.getUpdatedAt()
        );
    }

    private void fill(SystemRole role, SystemRoleRequest request) {
        role.setCode(normalizeCode(request.code()));
        role.setName(trim(request.name()));
        role.setDescription(trim(request.description()));
        role.setEnabled(request.enabled() == null || request.enabled());
    }

    private void requireCurrentSuperAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean allowed = authentication != null
                && SystemRoles.isSuperAdminUsername(authentication.getName())
                && authentication.getAuthorities().stream()
                .anyMatch(authority -> SystemRoles.ROLE_SUPER_ADMIN.equals(authority.getAuthority()));
        if (!allowed) {
            throw new AccessDeniedException("只有超级管理员可以执行该操作");
        }
    }

    private String normalizeCode(String code) {
        return trim(code).toUpperCase(Locale.ROOT);
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
