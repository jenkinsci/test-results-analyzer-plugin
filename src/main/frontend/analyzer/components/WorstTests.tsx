import { type BuildLabeler, numberLabels } from "../utils/buildLabels.ts";
import type { BrokenTest, FlakyTest } from "../utils/stats.ts";

function FailedBuildChips({
  builds,
  buildLabel,
}: {
  builds: { buildNumber: string; url?: string }[];
  buildLabel: BuildLabeler;
}) {
  return (
    <div className="tra-worst__builds">
      {builds.slice(0, 10).map((build) => {
        const label = buildLabel(build.buildNumber);
        const title = `Failed in build ${label.title}`;
        return build.url ? (
          <a
            key={build.buildNumber}
            className="tra-chip"
            href={build.url}
            title={title}
          >
            {label.short}
          </a>
        ) : (
          <span key={build.buildNumber} className="tra-chip" title={title}>
            {label.short}
          </span>
        );
      })}
    </div>
  );
}

export function WorstTests({
  tests,
  buildLabel = numberLabels,
}: {
  tests: BrokenTest[];
  buildLabel?: BuildLabeler;
}) {
  if (tests.length === 0) {
    return (
      <p className="jenkins-!-text-color-secondary">
        There are no failing tests.
      </p>
    );
  }
  return (
    <ol className="jenkins-card tra-worst">
      {tests.map((test) => (
        <li key={test.name} className="tra-worst__item">
          <div className="tra-worst__heading">
            <span className="tra-row__text">{test.name}</span>
            <span className="tra-stat tra-stat--failed">
              {test.builds.length}{" "}
              {test.builds.length === 1 ? "failure" : "failures"}
            </span>
          </div>
          <FailedBuildChips builds={test.builds} buildLabel={buildLabel} />
        </li>
      ))}
    </ol>
  );
}

export function FlakyTests({
  tests,
  buildLabel = numberLabels,
}: {
  tests: FlakyTest[];
  buildLabel?: BuildLabeler;
}) {
  if (tests.length === 0) {
    return (
      <p className="jenkins-!-text-color-secondary">
        There are no flaky tests.
      </p>
    );
  }
  return (
    <ol className="jenkins-card tra-worst">
      {tests.map((test) => {
        const score = test.score.toFixed(2);
        const flips = `${test.flips} ${test.flips === 1 ? "flip" : "flips"} across ${test.buildsObserved} builds`;
        return (
          <li key={test.name} className="tra-worst__item">
            <div className="tra-worst__heading">
              <span className="tra-row__text">{test.name}</span>
              <span
                className="tra-stat"
                title={flips}
                aria-label={`Flakiness score ${score}: ${flips}`}
              >
                {score} ({test.flips}/{test.buildsObserved})
              </span>
            </div>
            <FailedBuildChips builds={test.builds} buildLabel={buildLabel} />
          </li>
        );
      })}
    </ol>
  );
}
