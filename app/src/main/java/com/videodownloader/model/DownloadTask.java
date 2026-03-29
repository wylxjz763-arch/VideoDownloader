package com.videodownloader.model;

public class DownloadTask {
    public static final int STATUS_PENDING     = 0;
    public static final int STATUS_DOWNLOADING = 1;
    public static final int STATUS_PAUSED      = 2;
    public static final int STATUS_COMPLETED   = 3;
    public static final int STATUS_FAILED      = 4;

    private long   id;
    private String url;
    private String fileName;
    private String quality;
    private String format;
    private int    status;
    private int    progress;
    private long   downloadedBytes;
    private long   totalBytes;
    private long   createdAt;

    public DownloadTask() {
        this.createdAt = System.currentTimeMillis();
    }

    public long   getId()               { return id; }
    public void   setId(long id)        { this.id = id; }
    public String getUrl()              { return url; }
    public void   setUrl(String url)    { this.url = url; }
    public String getFileName()                    { return fileName; }
    public void   setFileName(String fileName)     { this.fileName = fileName; }
    public String getQuality()                     { return quality; }
    public void   setQuality(String quality)       { this.quality = quality; }
    public String getFormat()                      { return format; }
    public void   setFormat(String format)         { this.format = format; }
    public int    getStatus()                      { return status; }
    public void   setStatus(int status)            { this.status = status; }
    public int    getProgress()                    { return progress; }
    public void   setProgress(int progress)        { this.progress = progress; }
    public long   getDownloadedBytes()             { return downloadedBytes; }
    public void   setDownloadedBytes(long b)       { this.downloadedBytes = b; }
    public long   getTotalBytes()                  { return totalBytes; }
    public void   setTotalBytes(long totalBytes)   { this.totalBytes = totalBytes; }
    public long   getCreatedAt()                   { return createdAt; }
    public void   setCreatedAt(long createdAt)     { this.createdAt = createdAt; }

    public String getStatusLabel() {
        switch (status) {
            case STATUS_PENDING:     return "等待中";
            case STATUS_DOWNLOADING: return "下载中";
            case STATUS_PAUSED:      return "已暂停";
            case STATUS_COMPLETED:   return "已完成";
            case STATUS_FAILED:      return "失败";
            default:                 return "未知";
        }
    }
}
