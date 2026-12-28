use serde::{Deserialize, Serialize};
use std::collections::VecDeque;
use std::fs;
use std::time::Instant;

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct PerformanceSnapshot {
    pub session_uptime_secs: u64,
    pub mem_total_mb: Option<u64>,
    pub mem_available_mb: Option<u64>,
    pub mem_used_percent: Option<f32>,
    pub process_rss_mb: Option<f32>,
    pub load_avg_1m: Option<f32>,
    pub fps_sample_count: usize,
    pub fps_current: Option<f32>,
    pub fps_avg: Option<f32>,
    pub fps_min: Option<f32>,
    pub fps_max: Option<f32>,
}

pub struct PerformanceMonitor {
    started_at: Instant,
    fps_samples: VecDeque<f32>,
    max_samples: usize,
}

impl Default for PerformanceMonitor {
    fn default() -> Self {
        Self::new()
    }
}

impl PerformanceMonitor {
    pub fn new() -> Self {
        Self {
            started_at: Instant::now(),
            fps_samples: VecDeque::with_capacity(120),
            max_samples: 120,
        }
    }

    pub fn record_fps(&mut self, fps: f32) {
        if !fps.is_finite() || fps <= 0.0 || fps > 1000.0 {
            return;
        }
        if self.fps_samples.len() >= self.max_samples {
            self.fps_samples.pop_front();
        }
        self.fps_samples.push_back(fps);
    }

    pub fn snapshot(&self) -> PerformanceSnapshot {
        let (mem_total_kb, mem_avail_kb) = read_meminfo();
        let mem_total_mb = mem_total_kb.map(|k| k / 1024);
        let mem_available_mb = mem_avail_kb.map(|k| k / 1024);
        let mem_used_percent = match (mem_total_kb, mem_avail_kb) {
            (Some(t), Some(a)) if t > 0 && a <= t => {
                Some(((t - a) as f32 / t as f32) * 100.0)
            }
            _ => None,
        };
        let process_rss_mb = read_process_rss_kb().map(|k| k as f32 / 1024.0);
        let load_avg_1m = read_loadavg_1m();

        let (fps_current, fps_avg, fps_min, fps_max) = if self.fps_samples.is_empty() {
            (None, None, None, None)
        } else {
            let mut sum = 0.0_f32;
            let mut min = f32::MAX;
            let mut max = f32::MIN;
            for &s in &self.fps_samples {
                sum += s;
                if s < min {
                    min = s;
                }
                if s > max {
                    max = s;
                }
            }
            (
                self.fps_samples.back().copied(),
                Some(sum / self.fps_samples.len() as f32),
                Some(min),
                Some(max),
            )
        };

        PerformanceSnapshot {
            session_uptime_secs: self.started_at.elapsed().as_secs(),
            mem_total_mb,
            mem_available_mb,
            mem_used_percent,
            process_rss_mb,
            load_avg_1m,
            fps_sample_count: self.fps_samples.len(),
            fps_current,
            fps_avg,
            fps_min,
            fps_max,
        }
    }
}

fn parse_kb_line(content: &str, key: &str) -> Option<u64> {
    for line in content.lines() {
        if let Some(rest) = line.strip_prefix(key) {
            return rest
                .split_whitespace()
                .next()
                .and_then(|s| s.parse::<u64>().ok());
        }
    }
    None
}

fn read_meminfo() -> (Option<u64>, Option<u64>) {
    match fs::read_to_string("/proc/meminfo") {
        Ok(content) => (
            parse_kb_line(&content, "MemTotal:"),
            parse_kb_line(&content, "MemAvailable:"),
        ),
        Err(_) => (None, None),
    }
}

fn read_process_rss_kb() -> Option<u64> {
    let content = fs::read_to_string("/proc/self/status").ok()?;
    parse_kb_line(&content, "VmRSS:")
}

fn read_loadavg_1m() -> Option<f32> {
    let content = fs::read_to_string("/proc/loadavg").ok()?;
    content
        .split_whitespace()
        .next()
        .and_then(|s| s.parse::<f32>().ok())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn records_only_valid_fps_samples() {
        let mut mon = PerformanceMonitor::new();
        mon.record_fps(-5.0);
        mon.record_fps(f32::NAN);
        mon.record_fps(60.0);
        mon.record_fps(120.0);
        let snap = mon.snapshot();
        assert_eq!(snap.fps_sample_count, 2);
        assert_eq!(snap.fps_current, Some(120.0));
        assert_eq!(snap.fps_avg, Some(90.0));
        assert_eq!(snap.fps_min, Some(60.0));
        assert_eq!(snap.fps_max, Some(120.0));
    }

    #[test]
    fn reads_real_meminfo_on_linux() {
        let mon = PerformanceMonitor::new();
        let snap = mon.snapshot();
        if cfg!(target_os = "linux") {
            assert!(snap.mem_total_mb.unwrap_or(0) > 0);
        }
    }
}
