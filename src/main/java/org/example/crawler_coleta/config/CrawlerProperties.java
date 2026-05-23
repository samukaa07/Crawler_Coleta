package org.example.crawler_coleta.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Agrupa todas as configurações do crawler, lidas do application.yml.
 */
@Component
@ConfigurationProperties(prefix = "crawler")
public class CrawlerProperties {

    private String inputFile              = "input/urls.csv";
    private String outputFile             = "output/products_output.csv";
    private int    threads                = 5;
    private int    timeoutMs              = 15000;
    private long   delayBetweenRequestsMs = 500;
    private Retry  retry                  = new Retry();

    public String getInputFile()               { return inputFile; }
    public void   setInputFile(String v)       { this.inputFile = v; }

    public String getOutputFile()              { return outputFile; }
    public void   setOutputFile(String v)      { this.outputFile = v; }

    public int  getThreads()                   { return threads; }
    public void setThreads(int v)              { this.threads = v; }

    public int  getTimeoutMs()                 { return timeoutMs; }
    public void setTimeoutMs(int v)            { this.timeoutMs = v; }

    public long getDelayBetweenRequestsMs()    { return delayBetweenRequestsMs; }
    public void setDelayBetweenRequestsMs(long v){ this.delayBetweenRequestsMs = v; }

    public Retry getRetry()                    { return retry; }
    public void  setRetry(Retry v)             { this.retry = v; }

    public static class Retry {
        private int    maxAttempts = 3;
        private long   backoffMs   = 2000;
        private double multiplier  = 2.0;

        public int    getMaxAttempts()         { return maxAttempts; }
        public void   setMaxAttempts(int v)    { this.maxAttempts = v; }

        public long   getBackoffMs()           { return backoffMs; }
        public void   setBackoffMs(long v)     { this.backoffMs = v; }

        public double getMultiplier()          { return multiplier; }
        public void   setMultiplier(double v)  { this.multiplier = v; }
    }
}
