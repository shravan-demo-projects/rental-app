package com.rental.dto;

import java.util.List;

public class BulkInviteRowsRequest {
    private List<BulkInviteRow> rows;
    private Integer defaultExpiresInHours;

    public List<BulkInviteRow> getRows() { return rows; }
    public void setRows(List<BulkInviteRow> rows) { this.rows = rows; }

    public Integer getDefaultExpiresInHours() { return defaultExpiresInHours; }
    public void setDefaultExpiresInHours(Integer defaultExpiresInHours) { this.defaultExpiresInHours = defaultExpiresInHours; }
}
