package cz.petrexis.pallidium.plugin.testkit;

import cz.petrexis.pallidium.plugin.CheckResult;
import cz.petrexis.pallidium.plugin.DownloadStatus;
import cz.petrexis.pallidium.plugin.Downloader;
import cz.petrexis.pallidium.plugin.DownloaderException;
import cz.petrexis.pallidium.plugin.FileEntry;
import cz.petrexis.pallidium.plugin.Handle;
import cz.petrexis.pallidium.plugin.ProbeRequest;
import cz.petrexis.pallidium.plugin.ProbeStatus;
import cz.petrexis.pallidium.plugin.ProblemCode;
import cz.petrexis.pallidium.plugin.StartRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.stream.Collectors;

/** A {@link Downloader} over a {@link FakeTool}. File ids are the paths. */
public final class FakeDownloader implements Downloader {

    private final FakeTool tool;
    private boolean loginRefused;

    public FakeDownloader(FakeTool tool) {
        this.tool = tool;
    }

    @Override
    public CheckResult check() {
        synchronized (tool) {
            try {
                connect();
            } catch (DownloaderException e) {
                return CheckResult.failed(e.code(), e.getMessage());
            }
            return new CheckResult(Optional.of("fake 1.0"), Optional.of("/downloads"), List.of());
        }
    }

    @Override
    public Handle probe(ProbeRequest request) throws DownloaderException {
        synchronized (tool) {
            connect();
            FakeTool.Job job = tool.jobs.get(request.jobTag());
            if (job == null) {
                if (tool.foreign.contains(request.input()) || tool.jobs.values().stream().anyMatch(other -> other.input.equals(request.input()))) {
                    throw new DownloaderException(ProblemCode.ALREADY_IN_TOOL, "the tool already has this download");
                }
                job = new FakeTool.Job();
                job.input = request.input();
                job.folder = request.folder();
                job.files = tool.offers.getOrDefault(request.input(), tool.defaultFiles);
                job.pendingPolls = tool.pendingPolls;
                job.failure = tool.probeFailure;
                tool.jobs.put(request.jobTag(), job);
            }
            return new Handle(request.jobTag());
        }
    }

    @Override
    public ProbeStatus poll(Handle handle) throws DownloaderException {
        synchronized (tool) {
            FakeTool.Job job = find(handle);
            if (job.failure != null) {
                return new ProbeStatus.Failed(job.failure);
            }
            if (job.pendingPolls > 0) {
                job.pendingPolls--;
                return new ProbeStatus.Pending();
            }
            return new ProbeStatus.Ready(job.files.stream()
                    .map(file -> new FileEntry(file.path(), file.path(), OptionalLong.of(file.size()), FileEntry.Availability.ONLINE)).toList());
        }
    }

    @Override
    public void start(Handle handle, StartRequest request) throws DownloaderException {
        synchronized (tool) {
            FakeTool.Job job = find(handle);
            Set<String> known = job.files.stream().map(FakeFile::path).collect(Collectors.toSet());
            if (job.pendingPolls > 0 || !known.containsAll(request.fileIds())) {
                throw new DownloaderException(ProblemCode.TOOL_ERROR, "the files are not listed");
            }
            job.selected = request.fileIds();
            job.password = request.password().orElse(null);
        }
    }

    @Override
    public DownloadStatus status(Handle handle) throws DownloaderException {
        synchronized (tool) {
            FakeTool.Job job = find(handle);
            List<DownloadStatus.FileStatus> files = new ArrayList<>();
            long total = 0;
            long done = 0;
            for (FakeFile file : job.files) {
                if (job.selected != null && job.selected.contains(file.path())) {
                    long bytes = job.done.getOrDefault(file.path(), 0L);
                    total += file.size();
                    done += bytes;
                    files.add(new DownloadStatus.FileStatus(file.path(), file.path(), bytes, OptionalLong.of(file.size()),
                            bytes == file.size() ? DownloadStatus.State.COMPLETE : DownloadStatus.State.DOWNLOADING));
                }
            }
            boolean downloaded = job.selected != null && done == total;
            DownloadStatus.Attention attention = job.attention;
            if (attention == null && downloaded && tool.archivePassword != null && !tool.archivePassword.equals(job.password)) {
                attention = DownloadStatus.Attention.PASSWORD;
            }
            DownloadStatus.State state = attention != null ? DownloadStatus.State.NEEDS_ATTENTION
                    : job.selected == null || done == 0 ? DownloadStatus.State.QUEUED
                    : !downloaded ? DownloadStatus.State.DOWNLOADING
                    : job.extracting ? DownloadStatus.State.EXTRACTING
                    : DownloadStatus.State.COMPLETE;
            return new DownloadStatus(state, done, OptionalLong.of(total), OptionalLong.empty(), OptionalLong.empty(), Optional.ofNullable(attention),
                    Optional.empty(), files);
        }
    }

    @Override
    public void cancel(Handle handle, boolean deleteFiles) throws DownloaderException {
        synchronized (tool) {
            connect();
            tool.remove(handle.value(), deleteFiles);
        }
    }

    @Override
    public void release(Handle handle) throws DownloaderException {
        cancel(handle, false);
    }

    private FakeTool.Job find(Handle handle) throws DownloaderException {
        connect();
        FakeTool.Job job = tool.jobs.get(handle.value());
        if (job == null) {
            throw new DownloaderException(ProblemCode.NOT_FOUND, "the tool no longer has this request");
        }
        return job;
    }

    private void connect() throws DownloaderException {
        if (tool.unreachable) {
            throw new DownloaderException(ProblemCode.UNREACHABLE, "no answer from the tool");
        }
        if (!loginRefused && tool.rejectLogin) {
            tool.loginAttempts++;
            loginRefused = true;
        }
        if (loginRefused) {
            throw new DownloaderException(ProblemCode.LOGIN_REFUSED, "the tool refused the login");
        }
    }
}
