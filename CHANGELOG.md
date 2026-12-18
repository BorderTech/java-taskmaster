# Change log

## Release in-progress
* Switch from travis-ci to GitHub Actions #45
* Extract taskmaster-servlet-tools into its own repo java-servlet-tools. Projects using servlet-tools will need to add the new dependency as it is no longer provided by taskmaster-core #47
* Extract taskmaster-cache-helper into its own repo java-cache-helper #49
* Update `ServiceAction` interface to extend `Serializable` and add `@FunctionalInterface` #44
* Updated the following dependencies:
  * com.github.bordertech.common:qa-parent from 1.0.15 to 1.0.26
  * com.github.bordertech.taskmaster:cache-helper 1.0.0 to 1.0.1
  * com.github.bordertech.didums:didums-core from 1.0.4 to 1.0.6
  * javax.servlet:servlet-api from 2.5 to 4.0.1 (provided)
* Update github actions as latest qa-parent generates json SBOM automatically.
* Update `TaskFutureResult` to no longer have a special test for holding a TaskMasterException result.
* Update `TaskFutureWrapper` to handle expired CACHE entries and holding the result of the backing Future.
* Update `ResultHolder` interface and implementations to use `isSuccess` and `isFailure`:
  * Rename method `isResult` to `isSuccess` and provide default implementation
  * Rename method `isException` to `isFailure` and provide default implementations
  * Add new method `ifFailureThrowException` with default implementation
  * Update `ResultHolderDefault` to provide `success` and `failure` static methods to create instances of ResultHolder.
  * Update `ResultHolderMutable` to provide `toImmutable` method.
* Update `ExceptionUtil` to test for null exception parameter, use `NOOP_OUTPUT_STREAM` and honor original stack trace.
* Update `TaskFutureInProgress` to check both the `in-progress` and `results` cache when waiting for the other service to complete.
* Provide new `ServiceInvocationBuilder` class to make configuring and invoking service calls easier.
* Remove the multiple static methods on `ServiceHelper` which are replaced by `ServiceInvocationBuilder`.
* Remove `LogicalThreadPoolController` interface as this should be handled by the consuming projects.

## 2.0.0-beta-1
* Consolidate configuration properties into utility classes.
* TaskFuture result type extends Serializable.
* Refactor ResultHolder into an interface.
* Refactor ServiceHelper API to use submitSync and submitASync methods instead of passing a call type parameter into handle methods.
* ServiceHelper submitASync methods return a TaskFuture.
* New ServiceCacheUtil to provide default caches for service calls.

## 1.0.5
* Latest qa-parent and dependencies

## 1.0.4
* Latest qa-parent and dependencies

## 1.0.3
* Latest qa-parent and dependencies

## 1.0.2
* Switch from circleCI to travis-ci
* Project refactor:
  * Split project into submodules for taskmaster-core, cache-helper and service-helper.
  * Use backing "provider" interfaces for TaskMaster, CachingHelper and ServiceHelper.
  * ResultHolder and ServiceAction generic types now extends Serializable
* Provide ehcache implementation for caching and support XML config.

## 1.0.1
* Ability to run tasks in predefined thread pools
* RejectedTaskException for when TaskMaster could not execute the task.

## 1.0.0
* Initial version
