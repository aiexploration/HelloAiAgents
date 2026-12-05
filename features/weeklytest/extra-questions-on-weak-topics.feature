@R12 @wip
Feature: Extra, easier questions on weak topics
  A topic below 60% (Focus on the parent dashboard, R11) automatically gets extra, easier questions
  in the child's next weekly draft (R12). The test stays at 15 Maths and 15 English (R4): the extra
  questions take the place of other topics in the same subject, at most 6 in a test. They still need
  a parent's approval like every other question (R5). Topic scores come from the last 4 tests marked
  before the draft is made at 09:00 on the Saturday before release.

  Background:
    Given Sam's children are Aarav in Year 6 and Maya in Year 4
    And week 11 runs from Monday 9 November 2026
    And Aarav's week 11 test was sent by Aarav on Tuesday 10 November 2026 at 17:20, with 30 of 30 answered

  Rule: A topic below 60% gets extra, easier questions in next week's draft

    Background:
      Given it is Saturday 14 November 2026 at 09:00
      And Sam is signed in

    @api @decision
    Scenario: Aarav's weakest topic gets 6 extra, easier questions within the usual 15 and 15
      Given after week 11 "Ratio and sharing in a ratio" is Aarav's only topic below 60%, at 50%
      When Sam opens Aarav's week 12 draft
      Then it has 30 questions: 15 Maths and 15 English
      And 6 of the Maths questions are extra questions on "Ratio and sharing in a ratio"
      And the 6 extra questions start easier than Aarav's usual level and none of them is Challenging
      And each of the 6 extra questions needs approval

    @ui
    Scenario: Sam sees why a question was added
      Given after week 11 "Ratio and sharing in a ratio" is Aarav's only topic below 60%, at 50%
      When Sam opens Aarav's week 12 draft
      Then each of the 6 extra questions is labelled "Extra practice: Ratio and sharing in a ratio is below 60%"

    @api @decision
    Scenario Outline: The 6 extra questions are shared between the weakest topics
      Given after week 11 Aarav's topics below 60% are <topics below 60%>
      When Sam opens Aarav's week 12 draft
      Then it has 30 questions: 15 Maths and 15 English
      And its extra questions are <extra questions>

      Examples:
        | topics below 60%                                                                                                                | extra questions                                                                                                           |
        | "Ratio and sharing in a ratio" at 50%                                                                                           | 6 on "Ratio and sharing in a ratio"                                                                                       |
        | "Ratio and sharing in a ratio" at 50% and "Antonyms" at 55%                                                                     | 3 on "Ratio and sharing in a ratio" and 3 on "Antonyms"                                                                   |
        | "Ratio and sharing in a ratio" at 50%, "Antonyms" at 55%, "Inference in comprehension" at 58% and "Fractions of amounts" at 59% | 2 each on "Ratio and sharing in a ratio", "Antonyms" and "Inference in comprehension", and none on "Fractions of amounts" |

    @api @decision
    Scenario Outline: A topic at exactly 60% gets no extra questions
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
      And it is Saturday 28 November 2026 at 09:00
      And Sam is signed in
      When Sam opens Maya's week 14 draft
      Then its extra questions are 6 on "Antonyms"
      And Maya's week 13 draft, made on Saturday 21 November 2026 at 09:00, had no extra questions

  Rule: The child is not told which topics are weak

    @ui @decision
    Scenario: Extra questions look like any other question to Aarav
      Given Aarav's week 12 draft has 6 extra questions on "Ratio and sharing in a ratio"
      And Sam has approved all 30 questions in Aarav's week 12 draft
      And it is Monday 16 November 2026 at 07:00
      And Aarav has signed in on this device after Sam
      When Aarav goes through his week 12 test
      Then no question is labelled as extra practice
      And no topic score or band is shown to him
