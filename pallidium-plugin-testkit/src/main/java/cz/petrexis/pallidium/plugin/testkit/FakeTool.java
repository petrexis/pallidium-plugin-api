package cz.petrexis.pallidium.plugin.testkit;

import cz.petrexis.pallidium.plugin.DownloadStatus;
import cz.petrexis.pallidium.plugin.Input;
import cz.petrexis.pallidium.plugin.Problem;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * A download tool in memory. Its state outlives the {@link FakeDownloader}s, so a new downloader over the same tool is a restart. A test sets what an
 * input holds, moves the download on with {@link #advance()} or {@link #finish}, and injects faults. It can write the files to disk.
 */
public final class FakeTool {

    static final class Job {
        Input input;
        String folder;
        List<FakeFile> files;
        int pendingPolls;
        Set<String> selected;
        String password;
        final Map<String, Long> done = new LinkedHashMap<>();
        final Set<String> onDisk = new LinkedHashSet<>();
        DownloadStatus.Attention attention;
        Problem failure;
        boolean extracting;
        List<FakeFile> extracted = List.of();
    }

    final Map<String, Job> jobs = new HashMap<>();
    final Map<Input, List<FakeFile>> offers = new HashMap<>();
    final Set<Input> foreign = new HashSet<>();
    private final Function<String, Path> disk;

    List<FakeFile> defaultFiles = List.of(new FakeFile("Show/Show - 01.mkv", 4000), new FakeFile("Show/Show - 02.mkv", 6000));
    int pendingPolls = 1;
    boolean unreachable;
    boolean rejectLogin;
    int loginAttempts;
    Problem probeFailure;
    String archivePassword;

    /** A tool that writes nothing. */
    public FakeTool() {
        this.disk = null;
    }

    /** @param disk where this process finds the folder that the tool calls so; downloaded files are written there */
    public FakeTool(Function<String, Path> disk) {
        this.disk = disk;
    }

    /** What an input holds; inputs not named hold two videos. */
    public synchronized void offer(Input input, List<FakeFile> files) {
        offers.put(input, List.copyOf(files));
    }

    /** How many polls answer pending before the list is there. */
    public synchronized void pendingPolls(int polls) {
        pendingPolls = polls;
    }

    /** New probes end as failed with this problem; null again for none. */
    public synchronized void failProbes(Problem problem) {
        probeFailure = problem;
    }

    public synchronized void unreachable(boolean value) {
        unreachable = value;
    }

    public synchronized void rejectLogin(boolean value) {
        rejectLogin = value;
    }

    public synchronized int loginAttempts() {
        return loginAttempts;
    }

    /** Extraction of every started request waits for this password. */
    public synchronized void requireArchivePassword(String password) {
        archivePassword = password;
    }

    /** As a person adding the input to the tool by hand. */
    public synchronized void addByHand(Input input) {
        foreign.add(input);
    }

    public synchronized boolean hasByHand(Input input) {
        return foreign.contains(input);
    }

    public synchronized Set<String> jobTags() {
        return Set.copyOf(jobs.keySet());
    }

    /** The person removes the request in the tool; files stay. */
    public synchronized void disappear(String jobTag) {
        jobs.remove(jobTag);
    }

    public synchronized void needAttention(String jobTag, DownloadStatus.Attention attention) {
        job(jobTag).attention = attention;
    }

    /** Keeps the request in {@code EXTRACTING} until {@code false}. */
    public synchronized void extracting(String jobTag, boolean value) {
        job(jobTag).extracting = value;
    }

    /** Files that appear when the download completes and are never listed, as with an extracted archive. */
    public synchronized void extracts(String jobTag, List<FakeFile> files) {
        job(jobTag).extracted = List.copyOf(files);
    }

    /** Every started request gets a quarter of each selected file, at least one byte. */
    public synchronized void advance() {
        jobs.values().forEach(job -> progress(job, 4));
    }

    public synchronized void finish(String jobTag) {
        progress(job(jobTag), 1);
    }

    public synchronized long bytesDownloaded(String jobTag) {
        Job job = jobs.get(jobTag);
        return job == null ? 0 : job.done.values().stream().mapToLong(Long::longValue).sum();
    }

    /** The files the request has on disk, also after it is released. */
    public synchronized Set<String> filesOf(String jobTag) {
        Set<String> paths = new HashSet<>(kept.getOrDefault(jobTag, Set.of()));
        if (jobs.containsKey(jobTag)) {
            paths.addAll(jobs.get(jobTag).onDisk);
        }
        return paths;
    }

    private final Map<String, Set<String>> kept = new HashMap<>();

    Job job(String jobTag) {
        Job job = jobs.get(jobTag);
        if (job == null) {
            throw new IllegalStateException("no request " + jobTag);
        }
        return job;
    }

    void remove(String jobTag, boolean deleteFiles) {
        Job job = jobs.remove(jobTag);
        if (job == null) {
            return;
        }
        if (deleteFiles) {
            new ArrayList<>(job.onDisk).forEach(path -> delete(job, path));
        } else {
            kept.put(jobTag, Set.copyOf(job.onDisk));
        }
    }

    private void progress(Job job, int parts) {
        if (job.selected == null || job.attention != null) {
            return;
        }
        boolean complete = true;
        for (FakeFile file : job.files) {
            if (job.selected.contains(file.path())) {
                long now = Math.min(file.size(), job.done.getOrDefault(file.path(), 0L) + Math.max(1, (file.size() + parts - 1) / parts));
                job.done.put(file.path(), now);
                write(job, file.path(), now);
                complete &= now == file.size();
            }
        }
        if (complete) {
            job.extracted.forEach(file -> write(job, file.path(), file.size()));
        }
    }

    private void write(Job job, String path, long size) {
        job.onDisk.add(path);
        if (disk == null) {
            return;
        }
        Path file = disk.apply(job.folder).resolve(path);
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, new byte[Math.toIntExact(size)]);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void delete(Job job, String path) {
        job.onDisk.remove(path);
        if (disk == null) {
            return;
        }
        try {
            Files.deleteIfExists(disk.apply(job.folder).resolve(path));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
