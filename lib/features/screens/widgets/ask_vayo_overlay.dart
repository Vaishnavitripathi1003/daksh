import 'package:flutter/material.dart';

import '../chatWork/disc_chat/disc_chat_screen.dart';


class AskVayoFloatingWidget extends StatefulWidget {
  final String? primary;
  final String? secondary;
  const AskVayoFloatingWidget(this.primary, this.secondary, {super.key});

  @override
  State<AskVayoFloatingWidget> createState() => _AskVayoFloatingWidgetState();
}

class _AskVayoFloatingWidgetState extends State<AskVayoFloatingWidget>
    with SingleTickerProviderStateMixin {
  final bool _isVisible = true;
  late AnimationController _jumpController;
  late Animation<double> _jumpAnimation;

  @override
  void initState() {
    super.initState();
    _jumpController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 1600),
    )..repeat(reverse: true);

    _jumpAnimation = Tween<double>(begin: 0.0, end: 1.0).animate(
      CurvedAnimation(
        parent: _jumpController,
        curve: Curves.easeInOut,
      ),
    );
  }

  @override
  void dispose() {
    _jumpController.dispose();
    super.dispose();
  }

  static String getProfileCode({
    required String primary,
    required String secondary,
  }) {
    const Map<String, String> discMapping = {
      'dominant': 'D',
      'dominance': 'D',
      'influential': 'I',
      'influence': 'I',
      'steady': 'S',
      'steadiness': 'S',
      'compliant': 'C',
      'compliance': 'C',
      'd': 'D',
      'i': 'I',
      's': 'S',
      'c': 'C',
    };

    String normalize(String value) {
      return value.trim().replaceAll(RegExp(r'\s+'), ' ').toLowerCase();
    }

    final String? primaryCode = discMapping[normalize(primary)];
    final String? secondaryCode = discMapping[normalize(secondary)];

    if (primaryCode == null || secondaryCode == null) {
      throw ArgumentError('Invalid DISC styles: primary=$primary, secondary=$secondary',);
    }

    return '$primaryCode$secondaryCode';
  }


  void _openCounselor(BuildContext context) {
    String? profileCode;
    final p = widget.primary;
    final s = widget.secondary;
    if (p != null && p.isNotEmpty && s != null && s.isNotEmpty) {
      try {
        profileCode = getProfileCode(primary: p, secondary: s);
      } catch (_) {
        profileCode = null;
      }
    }
    Navigator.push(
      context,
      MaterialPageRoute(
        builder: (_) => DiscChatScreen(profileCode: profileCode),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    if (!_isVisible) return const SizedBox.shrink();

    final double screenHeight = MediaQuery.of(context).size.height;
    final double jumpDistance = screenHeight * 0.125; // ~1/8 of screen height

    return AnimatedBuilder(
      animation: _jumpAnimation,
      builder: (context, child) {
        return Transform.translate(
          offset: Offset(0, -_jumpAnimation.value * jumpDistance),
          child: child,
        );
      },
      child: Material(
        color: Colors.transparent,
        child: InkWell(
          onTap: () => _openCounselor(context),
          customBorder: const CircleBorder(),
          child: Container(
            width: 50,
            height: 50,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: const Color(0xFF090D16).withValues(alpha: 0.75),
              border: Border.all(
                color: const Color(0xFF00E5FF).withValues(alpha: 0.8),
                width: 1.5,
              ),
              boxShadow: [
                BoxShadow(
                  color: const Color(0xFF2563EB).withValues(alpha: 0.3),
                  blurRadius: 12,
                  spreadRadius: 1,
                  offset: const Offset(0, 4),
                ),
              ],
            ),
            child: CustomPaint(
              painter: _VayoRobotAvatarPainter(),
            ),
          ),
        ),
      ),
    );
  }
}

/// Custom Painter for Vayo's Robot Avatar Face
class _VayoRobotAvatarPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final center = Offset(size.width / 2, size.height / 2);

    // 1. Top Cyan Glowing Dot
    final cyanPaint = Paint()
      ..color = const Color(0xFF00E5FF)
      ..style = PaintingStyle.fill;

    canvas.drawCircle(Offset(center.dx, center.dy - 13), 2.5, cyanPaint);

    // 2. Visor Rect Outer Outline
    final visorOutlinePaint = Paint()
      ..color = const Color(0xFF00E5FF)
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.2;

    final visorRect = Rect.fromCenter(
      center: Offset(center.dx, center.dy - 2),
      width: 22,
      height: 11,
    );
    final visorRRect = RRect.fromRectAndRadius(visorRect, const Radius.circular(3.5));

    final visorFillPaint = Paint()
      ..color = const Color(0xFF030712)
      ..style = PaintingStyle.fill;

    canvas.drawRRect(visorRRect, visorFillPaint);
    canvas.drawRRect(visorRRect, visorOutlinePaint);

    // 3. Cyan Robot Eyes (Two Rectangles/Dots inside Visor)
    final eyePaint = Paint()
      ..color = const Color(0xFF00E5FF)
      ..style = PaintingStyle.fill;

    canvas.drawRRect(
      RRect.fromRectAndRadius(
        Rect.fromLTWH(center.dx - 6, center.dy - 4, 4, 3.5),
        const Radius.circular(1),
      ),
      eyePaint,
    );

    canvas.drawRRect(
      RRect.fromRectAndRadius(
        Rect.fromLTWH(center.dx + 2, center.dy - 4, 4, 3.5),
        const Radius.circular(1),
      ),
      eyePaint,
    );

    // 4. Purple/Blue Mouth Line
    final mouthPaint = Paint()
      ..color = const Color(0xFF818CF8)
      ..style = PaintingStyle.fill;

    canvas.drawRRect(
      RRect.fromRectAndRadius(
        Rect.fromLTWH(center.dx - 5, center.dy + 8, 10, 2.5),
        const Radius.circular(1.5),
      ),
      mouthPaint,
    );
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}
