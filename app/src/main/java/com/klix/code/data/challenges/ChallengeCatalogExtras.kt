package com.klix.code.data.challenges

internal object ChallengeCatalogExtras {

    val beginnerChallenges: List<CodingChallenge> = listOf(
        // Batch 2: Very Easy, Very Easy, Easy
        pyChallenge(
            id = "sum_two_numbers",
            title = "Add Two Numbers",
            shortTitle = "Add Two",
            description = "Return the sum of two numbers a and b.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "sum_two.py",
            previewSnippet = "add_numbers(2, 3)\n# -> 5",
            entrySymbol = "add_numbers",
            starterCode = """
                def add_numbers(a, b):
                    # Return the sum of a and b.
                    # TODO: return a + b
                    return 0


                if __name__ == "__main__":
                    print(add_numbers(2, 3))
            """.trimIndent(),
            testCases = listOf(
                intCase("pos", "add_numbers(2, 3) -> 5", "mod.add_numbers(2, 3)", "5"),
                intCase("mixed", "add_numbers(-4, 9) -> 5", "mod.add_numbers(-4, 9)", "5"),
                intCase("zeros", "add_numbers(0, 0) -> 0", "mod.add_numbers(0, 0)", "0"),
                intCase("neg", "add_numbers(-7, -3) -> -10", "mod.add_numbers(-7, -3)", "-10")
            )
        ),
        pyChallenge(
            id = "is_even_number",
            title = "Even Number Check",
            shortTitle = "Even Check",
            description = "Return True if integer n is even, otherwise False.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "is_even.py",
            previewSnippet = "is_even(4)\n# -> True",
            entrySymbol = "is_even",
            starterCode = """
                def is_even(n):
                    # Return True if n is divisible by 2, else False.
                    # TODO: check remainder when dividing by 2
                    return False


                if __name__ == "__main__":
                    print(is_even(4))
            """.trimIndent(),
            testCases = listOf(
                boolCase("even_pos", "4 is even -> True", "mod.is_even(4)", true),
                boolCase("odd_pos", "7 is odd -> False", "mod.is_even(7)", false),
                boolCase("zero", "0 is even -> True", "mod.is_even(0)", true),
                boolCase("even_neg", "-6 is even -> True", "mod.is_even(-6)", true)
            )
        ),
        pyChallenge(
            id = "count_vowels",
            title = "Count Vowels",
            shortTitle = "Count Vowels",
            description = "Count vowels (a, e, i, o, u, case-insensitive) in text.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "count_vowels.py",
            previewSnippet = "count_vowels(\"klix code\")\n# -> 3",
            entrySymbol = "count_vowels",
            starterCode = """
                def count_vowels(text):
                    # Return total count of vowels (a, e, i, o, u) ignoring case.
                    # TODO: count vowels in text
                    return 0


                if __name__ == "__main__":
                    print(count_vowels("klix code"))
            """.trimIndent(),
            testCases = listOf(
                intCase("phrase", "'klix code' -> 3", "mod.count_vowels('klix code')", "3"),
                intCase("upper", "'AEIOU' -> 5", "mod.count_vowels('AEIOU')", "5"),
                intCase("none", "'rhythm' -> 0", "mod.count_vowels('rhythm')", "0"),
                intCase("mixed", "'Programming' -> 3", "mod.count_vowels('Programming')", "3")
            )
        ),

        // Batch 3: Very Easy, Very Easy, Easy
        pyChallenge(
            id = "square_number",
            title = "Square a Number",
            shortTitle = "Square #",
            description = "Return the square of integer n (n multiplied by itself).",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "square_num.py",
            previewSnippet = "square(5)\n# -> 25",
            entrySymbol = "square",
            starterCode = """
                def square(n):
                    # Return n squared.
                    # TODO: compute n * n
                    return 0


                if __name__ == "__main__":
                    print(square(5))
            """.trimIndent(),
            testCases = listOf(
                intCase("pos", "square(5) -> 25", "mod.square(5)", "25"),
                intCase("neg", "square(-4) -> 16", "mod.square(-4)", "16"),
                intCase("zero", "square(0) -> 0", "mod.square(0)", "0"),
                intCase("twelve", "square(12) -> 144", "mod.square(12)", "144")
            )
        ),
        pyChallenge(
            id = "reverse_string",
            title = "Reverse String",
            shortTitle = "Reverse Str",
            description = "Return the string s reversed character by character.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "reverse_str.py",
            previewSnippet = "reverse_str(\"klix\")\n# -> \"xilk\"",
            entrySymbol = "reverse_str",
            starterCode = """
                def reverse_str(s):
                    # Return s reversed.
                    # TODO: reverse characters in s
                    return ""


                if __name__ == "__main__":
                    print(reverse_str("klix"))
            """.trimIndent(),
            testCases = listOf(
                strCase("word", "'klix' -> 'xilk'", "mod.reverse_str('klix')", "'xilk'"),
                strCase("alpha", "'abcde' -> 'edcba'", "mod.reverse_str('abcde')", "'edcba'"),
                strCase("empty", "'' -> ''", "mod.reverse_str('')", "''"),
                strCase("single", "'a' -> 'a'", "mod.reverse_str('a')", "'a'")
            )
        ),
        pyChallenge(
            id = "find_largest",
            title = "Find Largest Number",
            shortTitle = "Find Max",
            description = "Return the largest number in non-empty list nums.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "find_max.py",
            previewSnippet = "find_max([3, 9, 2, 7])\n# -> 9",
            entrySymbol = "find_max",
            starterCode = """
                def find_max(nums):
                    # Return the largest number in nums (handles negative numbers too).
                    # TODO: scan nums for the maximum value
                    return 0


                if __name__ == "__main__":
                    print(find_max([3, 9, 2, 7]))
            """.trimIndent(),
            testCases = listOf(
                intCase("basic", "[3, 9, 2, 7] -> 9", "mod.find_max([3, 9, 2, 7])", "9"),
                intCase("all_neg", "[-10, -3, -20] -> -3", "mod.find_max([-10, -3, -20])", "-3"),
                intCase("single", "[42] -> 42", "mod.find_max([42])", "42"),
                intCase("dups", "[5, 5, 1] -> 5", "mod.find_max([5, 5, 1])", "5")
            )
        ),

        // Batch 4: Very Easy, Very Easy, Easy
        pyChallenge(
            id = "max_of_two",
            title = "Max of Two",
            shortTitle = "Max of Two",
            description = "Return the larger of two integers a and b.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "max_of_two.py",
            previewSnippet = "max_two(3, 9)\n# -> 9",
            entrySymbol = "max_two",
            starterCode = """
                def max_two(a, b):
                    # Return the greater value between a and b.
                    # TODO: compare a and b
                    return 0


                if __name__ == "__main__":
                    print(max_two(3, 9))
            """.trimIndent(),
            testCases = listOf(
                intCase("second_bigger", "max_two(3, 9) -> 9", "mod.max_two(3, 9)", "9"),
                intCase("first_bigger", "max_two(10, 4) -> 10", "mod.max_two(10, 4)", "10"),
                intCase("negatives", "max_two(-5, -2) -> -2", "mod.max_two(-5, -2)", "-2"),
                intCase("equal", "max_two(7, 7) -> 7", "mod.max_two(7, 7)", "7")
            )
        ),
        pyChallenge(
            id = "greet_user",
            title = "Greet by Name",
            shortTitle = "Greet Name",
            description = "Return the greeting \"Hello, <name>!\" for the given name.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "greet_user.py",
            previewSnippet = "greet(\"Klix\")\n# -> \"Hello, Klix!\"",
            entrySymbol = "greet",
            starterCode = """
                def greet(name):
                    # Return "Hello, <name>!"
                    # TODO: format the greeting string
                    return ""


                if __name__ == "__main__":
                    print(greet("Klix"))
            """.trimIndent(),
            testCases = listOf(
                strCase("klix", "greet('Klix') -> 'Hello, Klix!'", "mod.greet('Klix')", "'Hello, Klix!'"),
                strCase("ada", "greet('Ada') -> 'Hello, Ada!'", "mod.greet('Ada')", "'Hello, Ada!'"),
                strCase("world", "greet('World') -> 'Hello, World!'", "mod.greet('World')", "'Hello, World!'")
            )
        ),
        pyChallenge(
            id = "factorial_calc",
            title = "Factorial",
            shortTitle = "Factorial",
            description = "Return n! (the factorial of non-negative integer n; 0! = 1).",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "factorial.py",
            previewSnippet = "factorial(5)\n# -> 120",
            entrySymbol = "factorial",
            starterCode = """
                def factorial(n):
                    # Return n! for n >= 0 (0! == 1).
                    # TODO: multiply integers 1..n
                    return 0


                if __name__ == "__main__":
                    print(factorial(5))
            """.trimIndent(),
            testCases = listOf(
                intCase("zero", "factorial(0) -> 1", "mod.factorial(0)", "1"),
                intCase("one", "factorial(1) -> 1", "mod.factorial(1)", "1"),
                intCase("five", "factorial(5) -> 120", "mod.factorial(5)", "120"),
                intCase("seven", "factorial(7) -> 5040", "mod.factorial(7)", "5040")
            )
        ),

        // Batch 5: Very Easy, Very Easy, Easy
        pyChallenge(
            id = "string_length",
            title = "String Length",
            shortTitle = "Text Length",
            description = "Return the total number of characters in string text.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "str_length.py",
            previewSnippet = "str_length(\"klix\")\n# -> 4",
            entrySymbol = "str_length",
            starterCode = """
                def str_length(text):
                    # Return the number of characters in text.
                    # TODO: return length of text
                    return 0


                if __name__ == "__main__":
                    print(str_length("klix"))
            """.trimIndent(),
            testCases = listOf(
                intCase("word", "'klix' -> 4", "mod.str_length('klix')", "4"),
                intCase("empty", "'' -> 0", "mod.str_length('')", "0"),
                intCase("space", "'hello world' -> 11", "mod.str_length('hello world')", "11")
            )
        ),
        pyChallenge(
            id = "celsius_to_fahrenheit",
            title = "Celsius to Fahrenheit",
            shortTitle = "C to F",
            description = "Convert Celsius temperature c to Fahrenheit: (c * 9 / 5) + 32.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "celsius_to_f.py",
            previewSnippet = "c_to_f(100)\n# -> 212",
            entrySymbol = "c_to_f",
            starterCode = """
                def c_to_f(c):
                    # Convert Celsius c to Fahrenheit using (c * 9 / 5) + 32.
                    # TODO: compute Fahrenheit value
                    return 0


                if __name__ == "__main__":
                    print(c_to_f(100))
            """.trimIndent(),
            testCases = listOf(
                numCase("freezing", "c_to_f(0) -> 32", "mod.c_to_f(0)", "32"),
                numCase("boiling", "c_to_f(100) -> 212", "mod.c_to_f(100)", "212"),
                numCase("minus40", "c_to_f(-40) -> -40", "mod.c_to_f(-40)", "-40"),
                numCase("warm", "c_to_f(25) -> 77", "mod.c_to_f(25)", "77")
            )
        ),
        pyChallenge(
            id = "filter_evens",
            title = "Filter Even Numbers",
            shortTitle = "Filter Evens",
            description = "Return a list of only the even integers from nums in original order.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "filter_evens.py",
            previewSnippet = "filter_evens([1, 2, 3, 4])\n# -> [2, 4]",
            entrySymbol = "filter_evens",
            starterCode = """
                def filter_evens(nums):
                    # Return a list of all even numbers from nums in order.
                    # TODO: keep items where n % 2 == 0
                    return []


                if __name__ == "__main__":
                    print(filter_evens([1, 2, 3, 4, 6]))
            """.trimIndent(),
            testCases = listOf(
                listCase("mixed", "[1, 2, 3, 4, 6] -> [2, 4, 6]", "mod.filter_evens([1, 2, 3, 4, 6])", "[2, 4, 6]"),
                listCase("all_odd", "[1, 3, 5] -> []", "mod.filter_evens([1, 3, 5])", "[]"),
                listCase("zero_neg", "[0, -2, 7, 8] -> [0, -2, 8]", "mod.filter_evens([0, -2, 7, 8])", "[0, -2, 8]")
            )
        ),

        // Batch 6: Very Easy, Very Easy, Easy
        pyChallenge(
            id = "first_and_last",
            title = "First and Last Item",
            shortTitle = "First & Last",
            description = "Return [first, last] elements of a non-empty list items.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "first_last.py",
            previewSnippet = "first_last([10, 20, 30])\n# -> [10, 30]",
            entrySymbol = "first_last",
            starterCode = """
                def first_last(items):
                    # Return a 2-item list [first, last] from non-empty items.
                    # TODO: index first (0) and last (-1) elements
                    return []


                if __name__ == "__main__":
                    print(first_last([10, 20, 30]))
            """.trimIndent(),
            testCases = listOf(
                listCase("nums", "[10, 20, 30] -> [10, 30]", "mod.first_last([10, 20, 30])", "[10, 30]"),
                listCase("single", "[5] -> [5, 5]", "mod.first_last([5])", "[5, 5]"),
                listCase("strings", "['a', 'b', 'c', 'd'] -> ['a', 'd']", "mod.first_last(['a', 'b', 'c', 'd'])", "['a', 'd']")
            )
        ),
        pyChallenge(
            id = "sum_list_items",
            title = "Sum of List",
            shortTitle = "Sum List",
            description = "Return the sum of all integers in nums (0 if empty).",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "sum_list.py",
            previewSnippet = "sum_list([1, 2, 3, 4])\n# -> 10",
            entrySymbol = "sum_list",
            starterCode = """
                def sum_list(nums):
                    # Return the total sum of numbers in nums.
                    # TODO: sum all numbers in nums
                    return 0


                if __name__ == "__main__":
                    print(sum_list([1, 2, 3, 4]))
            """.trimIndent(),
            testCases = listOf(
                intCase("basic", "[1, 2, 3, 4] -> 10", "mod.sum_list([1, 2, 3, 4])", "10"),
                intCase("mixed", "[-2, 5, -3] -> 0", "mod.sum_list([-2, 5, -3])", "0"),
                intCase("empty", "[] -> 0", "mod.sum_list([])", "0"),
                intCase("single", "[42] -> 42", "mod.sum_list([42])", "42")
            )
        ),
        pyChallenge(
            id = "count_word_occurrences",
            title = "Word Count",
            shortTitle = "Word Count",
            description = "Return the count of words in sentence, ignoring extra spaces.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "count_words.py",
            previewSnippet = "count_words(\"hello klix code\")\n# -> 3",
            entrySymbol = "count_words",
            starterCode = """
                def count_words(sentence):
                    # Return the number of words separated by whitespace.
                    # TODO: split sentence on whitespace and count tokens
                    return 0


                if __name__ == "__main__":
                    print(count_words("hello klix code"))
            """.trimIndent(),
            testCases = listOf(
                intCase("basic", "'hello klix code' -> 3", "mod.count_words('hello klix code')", "3"),
                intCase("spaces", "'  spaced   out  ' -> 2", "mod.count_words('  spaced   out  ')", "2"),
                intCase("empty", "'' -> 0", "mod.count_words('')", "0"),
                intCase("blank", "'   ' -> 0", "mod.count_words('   ')", "0")
            )
        ),

        // Batch 7: Very Easy, Very Easy, Easy
        pyChallenge(
            id = "absolute_value",
            title = "Absolute Value",
            shortTitle = "Abs Value",
            description = "Return the non-negative (absolute) value of integer n.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "abs_value.py",
            previewSnippet = "abs_val(-9)\n# -> 9",
            entrySymbol = "abs_val",
            starterCode = """
                def abs_val(n):
                    # Return the absolute value of n.
                    # TODO: return -n if n < 0 else n
                    return 0


                if __name__ == "__main__":
                    print(abs_val(-9))
            """.trimIndent(),
            testCases = listOf(
                intCase("neg", "abs_val(-9) -> 9", "mod.abs_val(-9)", "9"),
                intCase("pos", "abs_val(7) -> 7", "mod.abs_val(7)", "7"),
                intCase("zero", "abs_val(0) -> 0", "mod.abs_val(0)", "0"),
                intCase("large_neg", "abs_val(-100) -> 100", "mod.abs_val(-100)", "100")
            )
        ),
        pyChallenge(
            id = "double_list",
            title = "Double Every Item",
            shortTitle = "Double List",
            description = "Return a new list with every number in nums multiplied by 2.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "double_list.py",
            previewSnippet = "double_all([1, 2, 3])\n# -> [2, 4, 6]",
            entrySymbol = "double_all",
            starterCode = """
                def double_all(nums):
                    # Return a new list where each item is doubled.
                    # TODO: multiply each number by 2
                    return []


                if __name__ == "__main__":
                    print(double_all([1, 2, 3]))
            """.trimIndent(),
            testCases = listOf(
                listCase("basic", "[1, 2, 3] -> [2, 4, 6]", "mod.double_all([1, 2, 3])", "[2, 4, 6]"),
                listCase("mixed", "[-2, 0, 5] -> [-4, 0, 10]", "mod.double_all([-2, 0, 5])", "[-4, 0, 10]"),
                listCase("empty", "[] -> []", "mod.double_all([])", "[]")
            )
        ),
        pyChallenge(
            id = "is_prime_number",
            title = "Prime Number Check",
            shortTitle = "Prime Check",
            description = "Return True if integer n > 1 has no positive divisors other than 1 and n.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "is_prime.py",
            previewSnippet = "is_prime(17)\n# -> True",
            entrySymbol = "is_prime",
            starterCode = """
                def is_prime(n):
                    # Return True if n is prime, False otherwise.
                    # TODO: check divisors up to sqrt(n)
                    return False


                if __name__ == "__main__":
                    print(is_prime(17))
            """.trimIndent(),
            testCases = listOf(
                boolCase("two", "2 is prime -> True", "mod.is_prime(2)", true),
                boolCase("seventeen", "17 is prime -> True", "mod.is_prime(17)", true),
                boolCase("one", "1 is not prime -> False", "mod.is_prime(1)", false),
                boolCase("composite", "15 is not prime -> False", "mod.is_prime(15)", false),
                boolCase("zero", "0 is not prime -> False", "mod.is_prime(0)", false)
            )
        ),

        // Batch 8: Very Easy, Very Easy, Easy
        pyChallenge(
            id = "repeat_string",
            title = "Repeat String",
            shortTitle = "Repeat Text",
            description = "Return text repeated times times consecutively.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "repeat_text.py",
            previewSnippet = "repeat_text(\"ha\", 3)\n# -> \"hahaha\"",
            entrySymbol = "repeat_text",
            starterCode = """
                def repeat_text(text, times):
                    # Return text repeated 'times' times.
                    # TODO: repeat text
                    return ""


                if __name__ == "__main__":
                    print(repeat_text("ha", 3))
            """.trimIndent(),
            testCases = listOf(
                strCase("three", "('ha', 3) -> 'hahaha'", "mod.repeat_text('ha', 3)", "'hahaha'"),
                strCase("one", "('klix', 1) -> 'klix'", "mod.repeat_text('klix', 1)", "'klix'"),
                strCase("zero", "('go', 0) -> ''", "mod.repeat_text('go', 0)", "''")
            )
        ),
        pyChallenge(
            id = "last_digit",
            title = "Last Digit",
            shortTitle = "Last Digit",
            description = "Return the ones (last) digit of integer n as a non-negative integer.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "last_digit.py",
            previewSnippet = "last_digit(123)\n# -> 3",
            entrySymbol = "last_digit",
            starterCode = """
                def last_digit(n):
                    # Return the non-negative ones digit of integer n.
                    # TODO: use abs(n) % 10
                    return -1


                if __name__ == "__main__":
                    print(last_digit(123))
            """.trimIndent(),
            testCases = listOf(
                intCase("pos", "last_digit(123) -> 3", "mod.last_digit(123)", "3"),
                intCase("zero_end", "last_digit(40) -> 0", "mod.last_digit(40)", "0"),
                intCase("single", "last_digit(7) -> 7", "mod.last_digit(7)", "7"),
                intCase("neg", "last_digit(-58) -> 8", "mod.last_digit(-58)", "8")
            )
        ),
        pyChallenge(
            id = "fibonacci_nth",
            title = "Nth Fibonacci",
            shortTitle = "Fibonacci N",
            description = "Return the nth Fibonacci number where fib(0)=0, fib(1)=1, fib(2)=1, ...",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "fibonacci_n.py",
            previewSnippet = "fibonacci(6)\n# -> 8",
            entrySymbol = "fibonacci",
            starterCode = """
                def fibonacci(n):
                    # Return the nth Fibonacci number (0, 1, 1, 2, 3, 5, 8...).
                    # TODO: iteratively compute up to n
                    return -1


                if __name__ == "__main__":
                    print(fibonacci(6))
            """.trimIndent(),
            testCases = listOf(
                intCase("zero", "fibonacci(0) -> 0", "mod.fibonacci(0)", "0"),
                intCase("one", "fibonacci(1) -> 1", "mod.fibonacci(1)", "1"),
                intCase("six", "fibonacci(6) -> 8", "mod.fibonacci(6)", "8"),
                intCase("ten", "fibonacci(10) -> 55", "mod.fibonacci(10)", "55")
            )
        ),

        // Batch 9: Very Easy, Easy, Easy
        pyChallenge(
            id = "minutes_to_seconds",
            title = "Minutes to Seconds",
            shortTitle = "Min to Sec",
            description = "Convert whole or decimal minutes into total seconds.",
            difficulty = ChallengeDifficulty.VERY_EASY,
            fileName = "min_to_sec.py",
            previewSnippet = "to_seconds(5)\n# -> 300",
            entrySymbol = "to_seconds",
            starterCode = """
                def to_seconds(minutes):
                    # Return total seconds in the given minutes.
                    # TODO: multiply minutes by 60
                    return 0


                if __name__ == "__main__":
                    print(to_seconds(5))
            """.trimIndent(),
            testCases = listOf(
                numCase("five", "to_seconds(5) -> 300", "mod.to_seconds(5)", "300"),
                numCase("zero", "to_seconds(0) -> 0", "mod.to_seconds(0)", "0"),
                numCase("one", "to_seconds(1) -> 60", "mod.to_seconds(1)", "60"),
                numCase("half", "to_seconds(2.5) -> 150", "mod.to_seconds(2.5)", "150")
            )
        ),
        pyChallenge(
            id = "remove_duplicates_ordered",
            title = "Unique Items Ordered",
            shortTitle = "Unique List",
            description = "Return a new list with duplicates removed, preserving first-seen order.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "unique_ordered.py",
            previewSnippet = "unique_items([1, 2, 2, 3, 1])\n# -> [1, 2, 3]",
            entrySymbol = "unique_items",
            starterCode = """
                def unique_items(items):
                    # Return items without duplicates, keeping first-seen order.
                    # TODO: track seen elements
                    return []


                if __name__ == "__main__":
                    print(unique_items([1, 2, 2, 3, 1, 4]))
            """.trimIndent(),
            testCases = listOf(
                listCase("ints", "[1, 2, 2, 3, 1, 4] -> [1, 2, 3, 4]", "mod.unique_items([1, 2, 2, 3, 1, 4])", "[1, 2, 3, 4]"),
                listCase("strings", "['a', 'a', 'b'] -> ['a', 'b']", "mod.unique_items(['a', 'a', 'b'])", "['a', 'b']"),
                listCase("empty", "[] -> []", "mod.unique_items([])", "[]")
            )
        ),
        pyChallenge(
            id = "sum_of_digits",
            title = "Sum of Digits",
            shortTitle = "Digit Sum",
            description = "Return the sum of all digits of integer n (ignore minus sign).",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "digit_sum.py",
            previewSnippet = "sum_digits(123)\n# -> 6",
            entrySymbol = "sum_digits",
            starterCode = """
                def sum_digits(n):
                    # Return sum of digits in integer n (ignore negative sign).
                    # TODO: extract and sum digits of abs(n)
                    return 0


                if __name__ == "__main__":
                    print(sum_digits(123))
            """.trimIndent(),
            testCases = listOf(
                intCase("basic", "sum_digits(123) -> 6", "mod.sum_digits(123)", "6"),
                intCase("larger", "sum_digits(9045) -> 18", "mod.sum_digits(9045)", "18"),
                intCase("zero", "sum_digits(0) -> 0", "mod.sum_digits(0)", "0"),
                intCase("neg", "sum_digits(-47) -> 11", "mod.sum_digits(-47)", "11")
            )
        ),

        // Batch 10: Easy, Easy, Easy
        pyChallenge(
            id = "second_largest",
            title = "Second Largest",
            shortTitle = "2nd Largest",
            description = "Return the second largest distinct integer in nums, or None if fewer than 2 distinct values.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "second_max.py",
            previewSnippet = "second_largest([10, 20, 4, 45])\n# -> 20",
            entrySymbol = "second_largest",
            starterCode = """
                def second_largest(nums):
                    # Return the second largest distinct value, or None if not available.
                    # TODO: find second distinct maximum
                    return None


                if __name__ == "__main__":
                    print(second_largest([10, 20, 4, 45]))
            """.trimIndent(),
            testCases = listOf(
                intCase("basic", "[10, 20, 4, 45, 99] -> 45", "mod.second_largest([10, 20, 4, 45, 99])", "45"),
                intCase("dups", "[5, 5, 3] -> 3", "mod.second_largest([5, 5, 3])", "3"),
                rawCase("all_same", "[7, 7, 7] -> None", "_actual = mod.second_largest([7, 7, 7]); _expected = None; _ok = _actual is None", "None"),
                intCase("neg", "[-5, -1, -9] -> -5", "mod.second_largest([-5, -1, -9])", "-5")
            )
        ),
        pyChallenge(
            id = "merge_sorted_lists",
            title = "Merge Sorted Lists",
            shortTitle = "Merge Sorted",
            description = "Merge two ascending sorted lists a and b into one sorted list.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "merge_sorted.py",
            previewSnippet = "merge_sorted([1, 3], [2, 4])\n# -> [1, 2, 3, 4]",
            entrySymbol = "merge_sorted",
            starterCode = """
                def merge_sorted(a, b):
                    # Merge sorted lists a and b into a single sorted list.
                    # TODO: combine a and b in sorted order
                    return []


                if __name__ == "__main__":
                    print(merge_sorted([1, 3, 5], [2, 4, 6]))
            """.trimIndent(),
            testCases = listOf(
                listCase("interleaved", "([1, 3, 5], [2, 4, 6])", "mod.merge_sorted([1, 3, 5], [2, 4, 6])", "[1, 2, 3, 4, 5, 6]"),
                listCase("one_empty", "([], [1, 2])", "mod.merge_sorted([], [1, 2])", "[1, 2]"),
                listCase("dups", "([1, 2], [1, 3])", "mod.merge_sorted([1, 2], [1, 3])", "[1, 1, 2, 3]")
            )
        ),
        pyChallenge(
            id = "char_frequency",
            title = "Character Frequency",
            shortTitle = "Char Freq",
            description = "Return a dict mapping each character in text to its count.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "char_freq.py",
            previewSnippet = "char_frequency(\"aba\")\n# -> {'a': 2, 'b': 1}",
            entrySymbol = "char_frequency",
            starterCode = """
                def char_frequency(text):
                    # Return dictionary {char: count} for characters in text.
                    # TODO: count occurrences of each character
                    return {}


                if __name__ == "__main__":
                    print(char_frequency("aba"))
            """.trimIndent(),
            testCases = listOf(
                rawCase("aba", "'aba' -> {'a': 2, 'b': 1}", "_actual = mod.char_frequency('aba'); _expected = {'a': 2, 'b': 1}; _ok = isinstance(_actual, dict) and _actual == _expected", "{'a': 2, 'b': 1}"),
                rawCase("klix", "'klix' -> {'k': 1, 'l': 1, 'i': 1, 'x': 1}", "_actual = mod.char_frequency('klix'); _expected = {'k': 1, 'l': 1, 'i': 1, 'x': 1}; _ok = isinstance(_actual, dict) and _actual == _expected", "{'k': 1, 'l': 1, 'i': 1, 'x': 1}"),
                rawCase("empty", "'' -> {}", "_actual = mod.char_frequency(''); _expected = {}; _ok = isinstance(_actual, dict) and _actual == _expected", "{}")
            )
        ),

        // Batch 11: Easy, Easy, Easy
        pyChallenge(
            id = "title_case_words",
            title = "Title Case Sentence",
            shortTitle = "Title Case",
            description = "Capitalize first letter of each word and lowercase the rest, joined by single spaces.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "title_case.py",
            previewSnippet = "to_title_case(\"hello WORLD\")\n# -> \"Hello World\"",
            entrySymbol = "to_title_case",
            starterCode = """
                def to_title_case(sentence):
                    # Capitalize each word and join with single spaces.
                    # TODO: split words and format each word
                    return ""


                if __name__ == "__main__":
                    print(to_title_case("hello WORLD"))
            """.trimIndent(),
            testCases = listOf(
                strCase("mixed", "'hello WORLD' -> 'Hello World'", "mod.to_title_case('hello WORLD')", "'Hello World'"),
                strCase("spaces", "'  klix   code app ' -> 'Klix Code App'", "mod.to_title_case('  klix   code app ')", "'Klix Code App'"),
                strCase("empty", "'' -> ''", "mod.to_title_case('')", "''")
            )
        ),
        pyChallenge(
            id = "gcd_two_numbers",
            title = "Greatest Common Divisor",
            shortTitle = "GCD",
            description = "Return the greatest common divisor (positive) of two integers a and b.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "gcd_calc.py",
            previewSnippet = "gcd(12, 18)\n# -> 6",
            entrySymbol = "gcd",
            starterCode = """
                def gcd(a, b):
                    # Return the greatest common divisor of a and b.
                    # TODO: implement Euclidean algorithm
                    return 0


                if __name__ == "__main__":
                    print(gcd(12, 18))
            """.trimIndent(),
            testCases = listOf(
                intCase("common", "gcd(12, 18) -> 6", "mod.gcd(12, 18)", "6"),
                intCase("coprime", "gcd(7, 13) -> 1", "mod.gcd(7, 13)", "1"),
                intCase("with_zero", "gcd(25, 0) -> 25", "mod.gcd(25, 0)", "25"),
                intCase("neg", "gcd(-18, 24) -> 6", "mod.gcd(-18, 24)", "6")
            )
        ),
        pyChallenge(
            id = "balanced_parens",
            title = "Balanced Parentheses",
            shortTitle = "Valid Parens",
            description = "Return True if '(' and ')' characters in s are properly balanced.",
            difficulty = ChallengeDifficulty.EASY,
            fileName = "balanced_parens.py",
            previewSnippet = "is_balanced(\"(())()\")\n# -> True",
            entrySymbol = "is_balanced",
            starterCode = """
                def is_balanced(s):
                    # Return True if every '(' has a matching ')' in valid order.
                    # TODO: track open parenthesis balance
                    return False


                if __name__ == "__main__":
                    print(is_balanced("(())()"))
            """.trimIndent(),
            testCases = listOf(
                boolCase("valid", "'(())()' -> True", "mod.is_balanced('(())()')", true),
                boolCase("unclosed", "'(()' -> False", "mod.is_balanced('(()')", false),
                boolCase("wrong_order", "')(' -> False", "mod.is_balanced(')(')", false),
                boolCase("empty", "'' -> True", "mod.is_balanced('')", true)
            )
        )
    )

    private fun pyChallenge(
        id: String,
        title: String,
        shortTitle: String,
        description: String,
        difficulty: ChallengeDifficulty,
        fileName: String,
        previewSnippet: String,
        entrySymbol: String,
        starterCode: String,
        testCases: List<ChallengeTestCase>
    ): CodingChallenge = CodingChallenge(
        id = id,
        title = title,
        shortTitle = shortTitle,
        description = description,
        difficulty = difficulty,
        estimatedMinutes = if (difficulty == ChallengeDifficulty.VERY_EASY) 1 else 2,
        language = ChallengeLanguage.PYTHON,
        fileName = fileName,
        previewSnippet = previewSnippet,
        starterCode = starterCode,
        entrySymbol = entrySymbol,
        testCases = testCases
    )

    private fun intCase(id: String, name: String, callExpr: String, expectedPy: String) = ChallengeTestCase(
        id = id,
        name = name,
        setupAndCallPython = "_actual = $callExpr; _expected = $expectedPy; _ok = isinstance(_actual, int) and not isinstance(_actual, bool) and _actual == _expected",
        expectedDisplay = expectedPy
    )

    private fun numCase(id: String, name: String, callExpr: String, expectedPy: String) = ChallengeTestCase(
        id = id,
        name = name,
        setupAndCallPython = "_actual = $callExpr; _expected = $expectedPy; _ok = isinstance(_actual, (int, float)) and not isinstance(_actual, bool) and abs(_actual - _expected) < 1e-9",
        expectedDisplay = expectedPy
    )

    private fun boolCase(id: String, name: String, callExpr: String, expected: Boolean): ChallengeTestCase {
        val pyVal = if (expected) "True" else "False"
        return ChallengeTestCase(
            id = id,
            name = name,
            setupAndCallPython = "_actual = $callExpr; _expected = $pyVal; _ok = isinstance(_actual, bool) and _actual == _expected",
            expectedDisplay = pyVal
        )
    }

    private fun strCase(id: String, name: String, callExpr: String, expectedPy: String) = ChallengeTestCase(
        id = id,
        name = name,
        setupAndCallPython = "_actual = $callExpr; _expected = $expectedPy; _ok = isinstance(_actual, str) and _actual == _expected",
        expectedDisplay = expectedPy
    )

    private fun listCase(id: String, name: String, callExpr: String, expectedPy: String) = ChallengeTestCase(
        id = id,
        name = name,
        setupAndCallPython = "_actual = $callExpr; _expected = $expectedPy; _ok = isinstance(_actual, list) and _actual == _expected",
        expectedDisplay = expectedPy
    )

    private fun rawCase(id: String, name: String, setupAndCallPython: String, expectedDisplay: String) = ChallengeTestCase(
        id = id,
        name = name,
        setupAndCallPython = setupAndCallPython,
        expectedDisplay = expectedDisplay
    )
}

