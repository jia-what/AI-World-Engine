package com.aiworldengine.modules.user.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(@NotBlank(message="\u7528\u6237\u540d\u4e0d\u80fd\u4e3a\u7a7a") @Size(min=3, max=32, message="\u7528\u6237\u540d\u957f\u5ea6\u9700\u4e3a 3-32") @NotBlank(message="\u7528\u6237\u540d\u4e0d\u80fd\u4e3a\u7a7a") @Size(min=3, max=32, message="\u7528\u6237\u540d\u957f\u5ea6\u9700\u4e3a 3-32") String username, @NotBlank(message="\u5bc6\u7801\u4e0d\u80fd\u4e3a\u7a7a") @Size(min=6, max=64, message="\u5bc6\u7801\u957f\u5ea6\u9700\u4e3a 6-64") @NotBlank(message="\u5bc6\u7801\u4e0d\u80fd\u4e3a\u7a7a") @Size(min=6, max=64, message="\u5bc6\u7801\u957f\u5ea6\u9700\u4e3a 6-64") String password, String email) {
}

