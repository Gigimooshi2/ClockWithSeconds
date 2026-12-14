"""Boilerplate for the Dec 14 pair (eSIM Checker, 64 Bit Checker): same shared parts as the Dec 13 batch."""
import sys
sys.path.insert(0, '/home/claude/tr6')
import scaffold
scaffold.MODS = {  # module: (package, primary, dark, accent, card, minSdk)
    'esimchecker': ('com.suit.esimchecker', '#00838F', '#005662', '#FF7043', '#E0F7FA', 24),
    'bit64checker': ('com.suit.bit64checker', '#283593', '#1A237E', '#00C853', '#E8EAF6', 24),
}
scaffold.NIGHT = {'esimchecker': ('#80DEEA', '#FF8A65', '#16292C'), 'bit64checker': ('#9FA8DA', '#69F0AE', '#1B1F3A')}
if __name__ == '__main__': scaffold.main()
