package com.example.data

import kotlinx.coroutines.flow.Flow

class BrowserRepository(private val browserDao: BrowserDao) {

    val allHistory: Flow<List<HistoryItem>> = browserDao.getAllHistory()
    val allBookmarks: Flow<List<BookmarkItem>> = browserDao.getAllBookmarks()
    val allDownloads: Flow<List<DownloadItem>> = browserDao.getAllDownloads()

    // History Operations
    suspend fun addHistory(url: String, title: String) {
        val titleString = if (title.isBlank()) url else title
        browserDao.insertHistory(HistoryItem(url = url, title = titleString))
    }

    suspend fun removeHistory(item: HistoryItem) {
        browserDao.deleteHistory(item)
    }

    suspend fun clearAllHistory() {
        browserDao.clearHistory()
    }

    // Bookmark Operations
    suspend fun addBookmark(url: String, title: String) {
        val titleString = if (title.isBlank()) url else title
        browserDao.insertBookmark(BookmarkItem(url = url, title = titleString))
    }

    suspend fun removeBookmark(item: BookmarkItem) {
        browserDao.deleteBookmark(item)
    }

    suspend fun removeBookmarkByUrl(url: String) {
        browserDao.deleteBookmarkByUrl(url)
    }

    suspend fun isBookmarked(url: String): Boolean {
        return browserDao.isBookmarked(url)
    }

    // Download Operations
    suspend fun addDownload(url: String, title: String, filePath: String, mimeType: String, totalBytes: Long): Long {
        val download = DownloadItem(
            url = url,
            title = title,
            filePath = filePath,
            mimeType = mimeType,
            totalBytes = totalBytes,
            downloadedBytes = 0,
            status = 0 // Pending
        )
        return browserDao.insertDownload(download)
    }

    suspend fun updateDownloadProgress(id: Long, downloadedBytes: Long, status: Int) {
        browserDao.updateDownloadProgress(id, downloadedBytes, status)
    }

    suspend fun updateDownload(item: DownloadItem) {
        browserDao.updateDownload(item)
    }

    suspend fun getDownloadById(id: Long): DownloadItem? {
        return browserDao.getDownloadById(id)
    }

    suspend fun removeDownload(item: DownloadItem) {
        browserDao.deleteDownload(item)
    }
}
