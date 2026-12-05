@R11 @wip
Feature: Parent dashboard
  A parent sees how each of their children is doing, updated after each weekly test (R11): the
  score trend, the average score over the last 4 weeks and how it changed, the Maths and English
  split, the group rank, topic mastery, recent tests and what to focus on this week. Percentages are
  rounded down and unanswered questions count as wrong. Topic mastery uses the last 4 tests taken:
  Strong from 80%, Watch from 60% to 79%, Focus below 60%; rounding down means 79.9% is Watch.
  Extra questions on Focus topics are covered separately (R12, SCRUM-43). A parent sees only their
  own children, by nickname (N3).

  Background:
    Given Sam's children are Aarav in Year 6 and Maya in Year 4
    And week 11 runs from Monday 9 November 2026
    # Week 11 is set per Rule. Weeks 8-11: 22 + 24 + 24 + 26 = 96 of 120 = 80%. Weeks 4-7: 90 of 120 = 75%.
    # Maths weeks 8-11: 12 + 13 + 13 + 13 = 51 of 60 = 85%. English: 10 + 11 + 11 + 13 = 45 of 60 = 75%.
    And Aarav's weekly tests before week 11 were:
      | week | score | Maths | English | on time |
      | 4    | 21    | 11    | 10      | yes     |
      | 5    | 22    | 11    | 11      | yes     |
      | 6    | 23    | 12    | 11      | yes     |
      | 7    | 24    | 12    | 12      | yes     |
      | 8    | 22    | 12    | 10      | no      |
      | 9    | 24    | 13    | 11      | yes     |
      | 10   | 24    | 13    | 11      | yes     |

  Rule: Sam sees Aarav's scores, updated after each weekly test

    Background:
      Given it is Saturday 14 November 2026 at 10:00
      And Aarav's week 11 test was sent by Aarav on Tuesday 10 November 2026 at 17:20, with 30 of 30 answered
      And 26 of his answers were right, 13 in Maths and 13 in English
      And Sam is signed in

    @api @ui
    Scenario: The score trend and the 4-week average, compared with the 4 weeks before
      When Sam opens Aarav's dashboard
      Then he sees "Updated after each weekly test"
      And the "Weekly test score" trend shows 21, 22, 23, 24, 22, 24, 24 and 26 out of 30 for weeks 4 to 11
      And he sees "Avg score, last 4 weeks" of 80%, up 5 from 75% in the 4 weeks before

    @api @ui
    Scenario: The Maths and English split covers the last 4 weeks
      When Sam opens Aarav's dashboard
      Then he sees "Maths 85%" and "English 75%"

    @api @ui
    Scenario: The group rank matches this week's group ranking
      Given Aarav is 1st in this week's "Oakfield Friends" ranking with 342 points
      When Sam opens Aarav's dashboard
      Then he sees "Group rank this week: 1st in Oakfield Friends"

    @api @ui @decision
    Scenario: A child in no group has no group rank
      Given Aarav is not in any group
      When Sam opens Aarav's dashboard
      Then he sees no group rank for Aarav

    @api @ui @decision
    Scenario: Recent tests show the last 4 weeks, newest first, and how many were on time
      When Sam opens Aarav's dashboard
      Then he sees "Tests completed: 4 of 4, 3 on time"
      And under "Recent tests" he sees, in this order:
        | week    | score        | on time |
        | Week 11 | 26 out of 30 | yes     |
        | Week 10 | 24 out of 30 | yes     |
        | Week 9  | 24 out of 30 | yes     |
        | Week 8  | 22 out of 30 | no      |

  Rule: The dashboard changes as soon as a test is marked

    @api @ui @decision
    Scenario Outline: Week 11 appears the moment Aarav sends his test
      # Before week 11 is marked, weeks 7-10: 24 + 22 + 24 + 24 = 94 of 120 = 78.3%, shown as 78%.
      # Once sent with 26 right, weeks 8-11 give 96 of 120 = 80%.
      Given <state>
      And it is <when>
      And Sam is signed in
      When Sam opens Aarav's dashboard
      Then he sees "Avg score, last 4 weeks" of <average>
      And the newest of his "Recent tests" is <newest>

      Examples:
        | state                                                                                                            | when                              | average | newest  |
        | Aarav started his week 11 test on Tuesday 10 November 2026 at 17:00 and has answered 29 questions                | Tuesday 10 November 2026 at 17:19 | 78%     | Week 10 |
        | Aarav's week 11 test was sent by Aarav on Tuesday 10 November 2026 at 17:20, with 30 of 30 answered and 26 right | Tuesday 10 November 2026 at 17:20 | 80%     | Week 11 |

  Rule: Weeks not taken are shown but not averaged

    Background:
      Given it is Saturday 14 November 2026 at 10:00
      And Sam is signed in

    @api @decision
    Scenario: A week not taken shows as not taken and is left out of the average
      # Maya's 3 tests: 19 + 17 + 18 = 54 of 90 = 60%.
      Given Maya scored 19 out of 30 in week 8, did not take week 9, and scored 17 in week 10 and 18 in week 11
      And Maya's tests in weeks 8 and 10 were on time and her week 11 test was not
      When Sam opens Maya's dashboard
      Then he sees "Avg score, last 4 weeks" of 60%
      And he sees "Tests completed: 3 of 4, 2 on time"
      And under "Recent tests" week 9 shows "Not taken"

    @api @ui @decision
    Scenario: A child with no tests yet has an empty dashboard that says why
      Given Maya has not taken any weekly test yet
      When Sam opens Maya's dashboard
      Then he sees the message "Maya's progress will appear here after her first weekly test"
      And no average, rank, topics or focus are shown

  Rule: Topics are Strong from 80%, Watch from 60% to 79% and Focus below 60%

    Background:
      Given it is Saturday 14 November 2026 at 10:00
      And Aarav's week 11 test was sent by Aarav on Tuesday 10 November 2026 at 17:20, with 30 of 30 answered
      And Sam is signed in

    @api @ui
    Scenario: Topics are grouped by subject and banded
      # Antonyms: 4 of 6 = 66.7%, shown as 66%.
      Given Aarav's answers by topic over his last 4 tests are:
        | topic                        | right | asked |
        | Ratio and sharing in a ratio | 5     | 10    |
        | Fractions of amounts         | 9     | 10    |
        | Inference in comprehension   | 13    | 20    |
        | Antonyms                     | 4     | 6     |
      And all Aarav's other topics are at 80% or more
      When Sam opens Aarav's dashboard
      Then his topics include:
        | heading        | topic                        | shown | band   |
        | Maths topics   | Ratio and sharing in a ratio | 50%   | Focus  |
        | Maths topics   | Fractions of amounts         | 90%   | Strong |
        | English topics | Inference in comprehension   | 65%   | Watch  |
        | English topics | Antonyms                     | 66%   | Watch  |
      And "Areas to improve" lists Ratio and sharing in a ratio, Inference in comprehension and Antonyms, in that order

    @api @decision
    Scenario Outline: Band boundaries, with percentages rounded down and unanswered questions counted as wrong
      Given over his last 4 tests Aarav got <right> "Synonyms" questions right, <wrong> wrong and left <unanswered> unanswered
      When Sam opens Aarav's dashboard
      Then he sees "Synonyms" under "English topics" at <shown>, marked <band>

      Examples:
        | right | wrong | unanswered | shown | band   |
        | 4     | 1     | 0          | 80%   | Strong |
        | 19    | 5     | 0          | 79%   | Watch  |
        | 3     | 2     | 0          | 60%   | Watch  |
        | 13    | 9     | 0          | 59%   | Focus  |
        | 3     | 0     | 2          | 60%   | Watch  |

    @api @decision
    Scenario: Topic mastery only counts the last 4 tests taken
      # Weeks 8-11: 4 of 6 = 66%, Watch. Counting week 7 too would give 4 of 9 = 44%, Focus.
      Given Aarav got 0 of 3 "Antonyms" questions right in week 7
      And he got 4 of 6 "Antonyms" questions right in weeks 8 to 11
      When Sam opens Aarav's dashboard
      Then he sees "Antonyms" under "English topics" at 66%, marked Watch

  Rule: "Focus this week" names a topic below 60% and what next week's set will do about it

    Background:
      Given it is Saturday 14 November 2026 at 10:00
      And Aarav's week 11 test was sent by Aarav on Tuesday 10 November 2026 at 17:20, with 30 of 30 answered
      And Sam is signed in

    @api @ui @decision
    Scenario Outline: The focus message says whether the topic has just dropped below 60%
      Given "Ratio and sharing in a ratio" was at <after week 10> for Aarav after week 10 and is at <after week 11> after week 11
      And all Aarav's other topics are at 60% or more
      When Sam opens Aarav's dashboard
      Then he sees "Focus this week: <focus>"
      And he sees "<next week>"

      Examples:
        | after week 10 | after week 11 | focus                                            | next week                                                                                     |
        | 70%           | 50%           | Ratio and sharing in a ratio dropped below 60%.  | Next week's set will include 6 extra Ratio and sharing in a ratio questions, starting easier. |
        | 55%           | 50%           | Ratio and sharing in a ratio is still below 60%. | Next week's set will include 6 extra Ratio and sharing in a ratio questions, starting easier. |
        | 50%           | 60%           | no topic is below 60%.                           | Next week's set is the usual mix.                                                             |

  Rule: A parent sees only their own children

    Background:
      Given it is Saturday 14 November 2026 at 10:00
      And Zara from another family is in the group "Oakfield Friends" with Aarav
      And Priya is Zara's parent

    @api @ui @N3
    Scenario: Sam can choose only between his own children, shown by nickname
      Given Sam is signed in
      When Sam opens his dashboard
      Then he can choose between Aarav and Maya only
      And Zara does not appear
      And no surname, school, photo or email is shown for any child

    @api @ui @N3
    Scenario Outline: Nobody else can open Aarav's dashboard
      Given <session>
      When <who> tries to open Aarav's dashboard
      Then <outcome>
      And <who> does not see Aarav's scores, rank or topics

      Examples:
        | who     | session                                      | outcome                                       |
        | Priya   | Priya is signed in                           | she sees the message "Child not found"        |
        | Aarav   | Aarav has signed in on this device after Sam | he is asked for a parent's email and password |
        | someone | nobody is signed in                          | they are asked to sign in as a parent         |
