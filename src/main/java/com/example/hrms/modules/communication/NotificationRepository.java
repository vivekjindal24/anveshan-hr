package com.example.hrms.modules.communication;

import com.example.hrms.common.BaseRepository;

import java.util.List;

public interface NotificationRepository extends BaseRepository<Notification> {

    List<Notification> findByTenantIdAndRecipientIdAndStatus(String tenantId, Long recipientId, String status);
}
