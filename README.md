# TaskMaster

## Status
[![Build Status](https://github.com/BorderTech/java-taskmaster/actions/workflows/github-actions-build.yml/badge.svg)](https://github.com/BorderTech/java-taskmaster/actions/workflows/github-actions-build.yml)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=bordertech-java-taskmaster&metric=alert_status)](https://sonarcloud.io/dashboard?id=bordertech-java-taskmaster)
[![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=bordertech-java-taskmaster&metric=reliability_rating)](https://sonarcloud.io/dashboard?id=bordertech-java-taskmaster)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=bordertech-java-taskmaster&metric=coverage)](https://sonarcloud.io/dashboard?id=bordertech-java-taskmaster)
[![Javadocs](https://www.javadoc.io/badge/com.github.bordertech.taskmaster/taskmaster-core.svg)](https://www.javadoc.io/doc/com.github.bordertech.taskmaster/taskmaster-core)
[![Maven Central](https://img.shields.io/maven-central/v/com.github.bordertech.taskmaster/taskmaster-core.svg?label=Maven%20Central)](https://search.maven.org/search?q=g:%22com.github.bordertech.taskmaster%22%20AND%20a:%22taskmaster-core%22)

## Content

- [What is TaskMaster](#what-is-taskmaster)
- [Why use TaskMaster](#why-use-taskmaster)
- [Getting Started](#getting-started)
- [Usage](#usage)
- [Contributing](#contributing)

## What is TaskMaster

Utilities for running asynchronous tasks, invoking services, and working with JCache in stateful Java web applications.

## Why use TaskMaster

TaskMaster provides a bridge between background tasks and Serializable HTTP sessions. Web frameworks that serialize
`HttpSession` state (such as WComponents, Wicket, or JSF) cannot store standard `java.util.concurrent.Future`
instances directly because they are tied to live server threads. `TaskMaster` solves this by keeping active `Future`
instances in a heap-only JCache store and exposing a serializable `TaskFuture` handle to the web tier.

The `ServiceHelper` class helps applications submit ASYNC service calls.

The `LogicalThreadPool` class provides per session throttling. Even with virtual threads, you often want to
prevent a single user session from spawning 50 concurrent backend calls. While a Semaphore does the heavy lifting,
a named, configurable, serializable session limiter still saves glue code in stateful UI frameworks.

## Getting Started

### Modules

* **taskmaster-core** – Core `TaskMaster` API, logical thread pools, and serializable `TaskFuture` abstractions.
* **taskmaster-service-helper** – Synchronous and asynchronous service invocation with optional result caching.

### Add Maven Dependencies

Add `taskmaster-core` (and `taskmaster-service-helper` if using `ServiceHelper`) to your `pom.xml`:

```xml
<dependency>
    <groupId>com.github.bordertech.taskmaster</groupId>
    <artifactId>taskmaster-core</artifactId>
    <version>2.0.0</version>
</dependency>

<dependency>
    <groupId>com.github.bordertech.taskmaster</groupId>
    <artifactId>taskmaster-service-helper</artifactId>
    <version>2.0.0</version>
</dependency>
```

You will also need a JCache (JSR-107) provider on your classpath, such as Ehcache:

```xml
<dependency>
    <groupId>org.ehcache</groupId>
    <artifactId>ehcache</artifactId>
    <version>3.11.1</version>
</dependency>
```

Refer to [java-cache-helper](https://github.com/BorderTech/java-cache-helper) for more details on configuring a cache.

### Shutdown on Application Stop

When using the default `ExecutorService`-based provider, shut down `TaskMaster` in your application's `ServletContextListener`:

```java
@Override
public void contextDestroyed(final ServletContextEvent event) {
    TaskMaster.shutdown();
}
```

Refer to `TaskContextListener` class for an example.
Refer to [java-servlet-tools](https://github.com/BorderTech/java-servlet-tools) for more examples on configuring servlet context listeners.

## Usage

### Running Async Tasks (`TaskMaster`)

Submit a `Runnable` along with a serializable result value:

```java
TaskFuture<String> future = TaskMaster.submit(() -> {
    // Perform background work
}, "DONE");

// Safe to store `future` in a serializable session component
if (future.isDone()) {
    String outcome = future.get();
}
```

To run the task on a named logical thread pool:

```java
TaskFuture<String> future = TaskMaster.submit(task, "DONE", "reportsPool");
```

### Invoking Services (`ServiceHelper`)

Use `ServiceHelper.builder(...)` to configure and execute a `ServiceAction` synchronously or asynchronously.

#### Synchronous Invocation

```java
ResultHolder<SearchCriteria, SearchResult> holder = ServiceHelper
        .builder(criteria, myServiceAction)
        .invokeSync();

SearchResult result = holder.getResult();
```

#### Asynchronous Invocation

```java
TaskFuture<ResultHolder<SearchCriteria, SearchResult>> future = ServiceHelper
        .builder(criteria, myServiceAction)
        .submitAsync();
```

#### Custom Thread Pool and JCache Result Caching

Chain `.pool(...)`, `.cache(...)`, and `.cacheException()` to control thread pool routing and cache service responses (and optionally exceptions) in a JCache instance:

```java
TaskFuture<ResultHolder<SearchCriteria, SearchResult>> future = ServiceHelper
        .builder(criteria, myServiceAction)
        .pool("externalServicePool")
        .cache(resultCache, "search:" + criteria.getId())
        .cacheException()
        .submitAsync();
```

### Use local task handles without a cache

If a submitted task handle stays in one JVM and is never stored in a serialized session, set
`bordertech.taskmaster.future.cache.enabled=false`. New submissions then hold the backing future
in a transient field without placing it in JCache. The default is `true` to preserve session behavior.

A deserialized local handle is done and both forms of `get` throw `ExecutionException`.
Serializing the handle does not cancel the original task. This setting only affects the backing future,
not other caches such as service results.

### Configure Providers (Optional)

`TaskMaster` and `ServiceHelper` use [Didums](https://github.com/BorderTech/didums) to resolve their backing provider implementations:

| Interface | Default Implementation |
| --- | --- |
| `com.github.bordertech.taskmaster.TaskMasterProvider` | `com.github.bordertech.taskmaster.impl.TaskMasterProviderExecutorService` |
| `com.github.bordertech.taskmaster.service.ServiceHelperProvider` | `com.github.bordertech.taskmaster.service.impl.ServiceHelperProviderDefault` |

To override a default provider (for example, to integrate with a container-managed executor), set the implementation property in `bordertech-app.properties`:

```properties
bordertech.factory.impl.com.github.bordertech.taskmaster.TaskMasterProvider=com.example.CustomTaskMasterProvider
bordertech.factory.impl.com.github.bordertech.taskmaster.service.ServiceHelperProvider=com.example.CustomServiceHelperProvider
```

Refer to [Didums](https://github.com/BorderTech/didums) for more details on how the factory pattern and `DidumsBinder` modules can be used.

## Contributing

Refer to these guidelines for [Workflow](https://github.com/BorderTech/java-common/wiki/Workflow) and [Releasing](https://github.com/BorderTech/java-common/wiki/Releasing).
