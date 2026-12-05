@R12 @wip
Feature: Extra, easier questions on weak topics
  Every topic below 60% (Focus, R11) gets extra, easier questions in the next weekly draft (R12),
  in place of other topics in the same subject, so the test stays 15 Maths and 15 English (R4).
  6 extra questions are shared as evenly as possible, any left over going to the weakest first
  (equal scores in topics.yaml order); with more than 6 Focus topics, each gets 1. They are levelled
  one year below the child's where the topic is taught in that year, never Challenging, and still
  need approval (R5). Scores come from the last 4 tests marked before the Saturday 09:00 draft.

  Background:
    Given Sam's children are Aarav in Year 6 and Maya in Year 4
    And week 11 runs from Monday 9 November 2026
    And Aarav's week 11 test was sent by Aarav on Tuesday 10 November 2026 at 17:20, with 30 of 30 answered

  Rule: Every topic below 60% gets extra, easier questions in next week's draft

    Background:
      Given it is Saturday 14 November 2026 at 09:00
      And Sam is signed in

    @api @decision
    Scenario: Aarav's only Focus topic gets 6 extra questions within the usual 15 and 15
      Given after week 11 "Ratio and sharing in a ratio" is Aarav's only topic below 60%, at 50%
      When Sam opens Aarav's week 12 draft
      Then it has 30 questions: 15 Maths and 15 English
      And 6 of the Maths questions are extra questions on "Ratio and sharing in a ratio"
      And each of the 6 extra questions needs approval

    @api @decision
    Scenario Outline: Extra questions are levelled one year below where the topic allows, and are never Challenging
      # "Ratio and sharing in a ratio" is taught from Year 6; "Inference in comprehension" from Year 4.
      Given after week 11 "<topic>" is Aarav's only topic below 60%, at 50%
      When Sam opens Aarav's week 12 draft
      Then its 6 extra questions on "<topic>" are levelled to Year <year>
      And none of them is a Challenging question

      Examples:
        | topic                        | year |
        | Inference in comprehension   | 5    |
        | Ratio and sharing in a ratio | 6    |

    @api @ui
    Scenario: Sam sees why a question was added
      Given after week 11 "Ratio and sharing in a ratio" is Aarav's only topic below 60%, at 50%
      When Sam opens Aarav's week 12 draft
      Then each of the 6 extra questions is labelled "Extra practice: Ratio and sharing in a ratio is below 60%"

    @api @decision
    Scenario Outline: The 6 extra questions are shared between all the Focus topics, weakest first
      # Topic list order: "Fractions of amounts", "Ratio and sharing in a ratio", "Inference in comprehension", "Antonyms".
      Given after week 11 Aarav's topics below 60% are <topics below 60%>
      When Sam opens Aarav's week 12 draft
      Then it has 30 questions: 15 Maths and 15 English
      And its extra questions are <extra questions>

      Examples:
        | topics below 60%                                                                                                                | extra questions                                                                                    |
        | "Ratio and sharing in a ratio" at 50%                                                                                           | 6 on "Ratio and sharing in a ratio"                                                                |
        | "Ratio and sharing in a ratio" at 50% and "Antonyms" at 55%                                                                     | 3 on "Ratio and sharing in a ratio" and 3 on "Antonyms"                                            |
        | "Ratio and sharing in a ratio" at 50%, "Antonyms" at 55% and "Inference in comprehension" at 58%                                | 2 each on "Ratio and sharing in a ratio", "Antonyms" and "Inference in comprehension"              |
        | "Ratio and sharing in a ratio" at 50%, "Antonyms" at 55%, "Inference in comprehension" at 58% and "Fractions of amounts" at 59% | 2 each on "Ratio and sharing in a ratio" and "Antonyms", 1 each on the other two                   |
        | "Ratio and sharing in a ratio" at 50%, "Antonyms" at 55%, "Inference in comprehension" at 55% and "Fractions of amounts" at 59% | 2 each on "Ratio and sharing in a ratio" and "Inference in comprehension", 1 each on the other two |

    @api @decision
    Scenario: With more than 6 Focus topics, each gets 1 extra question
      Given after week 11 7 of Aarav's topics are below 60%, 4 in Maths and 3 in English
      When Sam opens Aarav's week 12 draft
      Then it has 30 questions: 15 Maths and 15 English
      And its extra questions are 1 on each of the 7 topics below 60%

    @api @decision
    Scenario Outline: A topic at exactly 60% is not Focus and gets no extra questions
      # 13 of 22 = 59.1%; 3 of 5 = 60%.
      Given over his last 4 tests Aarav got <right> of <asked> "Inference in comprehension" questions right
      And all Aarav's other topics are at 60% or more
      When Sam opens Aarav's week 12 draft
      Then its extra questions are <extra questions>

      Examples:
        | right | asked | extra questions                        |
        | 13    | 22    | 6 on "Inference in comprehension"      |
        | 3     | 5     | none, so it is the usual mix of topics |

  Rule: Only tests marked before the draft is made count towards it

    @api @decision
    Scenario: A test sent after Saturday 09:00 counts from the draft after next
      Given after week 11 none of Maya's topics was below 60%, and "Antonyms" was at 70%
      And Maya's week 12 test was sent by Maya on Sunday 22 November 2026 at 18:00, with 30 of 30 answered
      And after it "Antonyms" is Maya's only topic below 60%, at 50%
      And Maya has not taken her week 13 test
      And it is Saturday 28 November 2026 at 09:00
      And Sam is signed in
      When Sam opens Maya's week 14 draft
      Then its extra questions are 6 on "Antonyms"
      And Maya's week 13 draft, made on Saturday 21 November 2026 at 09:00, had no extra questions

  Rule: The child is not told which topics are weak

    @api @ui @decision
    Scenario: Extra questions look like any other question to Aarav
      Given Aarav's week 12 draft has 6 extra questions on "Ratio and sharing in a ratio"
      And Sam has approved all 30 questions in Aarav's week 12 draft
      And it is Monday 16 November 2026 at 07:00
      And Aarav has signed in on this device after Sam
      When Aarav goes through his week 12 test
      Then no question is labelled as extra practice
      And no topic score or band is shown to him
